package dungntth08581.service;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import fourSome.util.JsonTableAccess;
import fourSome.util.JsonUnitOfWork;
import fourSome.util.PayOSUtil;
import linhhqth08598.service.NotificationService;
import java.math.BigDecimal;
import java.math.RoundingMode;

/** PayOS payment orchestration; all GearZone persistence is JSON-only. */
public class PaymentService {
    public static final String METHOD_COD="COD", METHOD_PAYOS="PAYOS";
    private static final int LINK_EXPIRE_SECONDS=15*60;
    public static final int NOT_FOUND=0,PAID_NOW=1,ALREADY_PAID=2,AMOUNT_MISMATCH=3,ERROR=4;
    private final NotificationService notifications=new NotificationService();
    public static class LinkResult{public String url,error;}
    public static class SyncResult{public Integer orderId;public boolean paid,error;public String message;}
    private static int num(JsonObject o,String k){return o==null||!o.has(k)||o.get(k).isJsonNull()?0:o.get(k).getAsInt();}
    private static String str(JsonObject o,String k){return o==null||!o.has(k)||o.get(k).isJsonNull()?null:o.get(k).getAsString();}
    private static String now(){return java.time.LocalDateTime.now().toString();}

    public LinkResult createLink(int userId,int orderId,String baseUrl){
        return createLinkInternal(userId, orderId, baseUrl, false, null);
    }

    public LinkResult createLink(int userId,int orderId,String baseUrl,String browserOrigin){
        return createLinkInternal(userId, orderId, baseUrl, false, browserOrigin);
    }

    /** Admin mở trang PayOS trên thiết bị tại quầy; callback quay lại chi tiết admin. */
    public LinkResult createAdminLink(int userId,int orderId,String baseUrl){
        return createLinkInternal(userId, orderId, baseUrl, true, null);
    }

    public LinkResult createAdminLink(int userId,int orderId,String baseUrl,String browserOrigin){
        return createLinkInternal(userId, orderId, baseUrl, true, browserOrigin);
    }

    private LinkResult createLinkInternal(int userId,int orderId,String baseUrl,boolean adminReturn,String browserOrigin){
        LinkResult r=new LinkResult();
        if(!PayOSUtil.isConfigured()){r.error="Cổng thanh toán PayOS chưa được cấu hình!";return r;}
        try{
            JsonObject payment=null,order=JsonTableAccess.find(JsonTableAccess.rows("orders"),"order_id",orderId);
            if(order==null||num(order,"user_id")!=userId){r.error="Không tìm thấy đơn hàng!";return r;}
            for(JsonElement e:JsonTableAccess.rows("payments")){JsonObject p=e.getAsJsonObject();if(num(p,"order_id")==orderId&&METHOD_PAYOS.equals(str(p,"payment_method"))&&(payment==null||num(p,"payment_id")>num(payment,"payment_id")))payment=p;}
            if(payment==null){r.error="Đơn này không thanh toán online!";return r;}
            String paymentStatus=str(payment,"payment_status");
            if(("PAID".equals(paymentStatus)||!("PENDING".equals(paymentStatus)||"FAILED".equals(paymentStatus)||"CANCELLED".equals(paymentStatus)||"EXPIRED".equals(paymentStatus)))||!("PENDING_PAYMENT".equals(str(order,"order_status"))||"PENDING".equals(str(order,"order_status")))){r.error="Đơn hàng không còn ở trạng thái chờ thanh toán!";return r;}
            String old=str(payment,"transaction_code");
            if(old!=null&&old.matches("\\d+")){
                PayOSUtil.PaymentInfo oldInfo=PayOSUtil.getPaymentInfo(Long.parseLong(old));
                if(oldInfo.ok&&"PAID".equals(oldInfo.status)){markPaid(old,oldInfo.amountPaid,oldInfo.reference);r.error="PayOS đã ghi nhận thanh toán cho đơn này!";return r;}
                if(oldInfo.ok&&("PENDING".equals(oldInfo.status)||"PROCESSING".equals(oldInfo.status)))PayOSUtil.cancelPaymentLink(Long.parseLong(old),"Tao lai link");
            }
            BigDecimal amount=payment.get("amount").getAsBigDecimal();int money=amount.setScale(0,RoundingMode.HALF_UP).intValueExact();
            if(money<=0){r.error="Đơn 0 đồng không cần thanh toán online!";return r;}
            long code=System.currentTimeMillis()*1000L+(orderId%1000);String desc=("Thanh toan don "+orderId);if(desc.length()>25)desc=desc.substring(0,25);
            String callbackUrl=baseUrl+"/payment-callback";
            if(adminReturn){
                callbackUrl += "?source=admin";
            }else{
                String accessToken=fourSome.util.GuestData.createOrderAccessToken(orderId,userId);
                callbackUrl += "?orderToken="+java.net.URLEncoder.encode(accessToken,java.nio.charset.StandardCharsets.UTF_8);
            }
            String returnToken=fourSome.util.GuestData.createPayOsReturnToken(browserOrigin);
            if(returnToken!=null){
                callbackUrl += (callbackUrl.contains("?")?"&":"?")
                        +"returnToken="+java.net.URLEncoder.encode(returnToken,java.nio.charset.StandardCharsets.UTF_8);
            }
            PayOSUtil.LinkResult link=PayOSUtil.createPaymentLink(code,money,desc,callbackUrl,callbackUrl,LINK_EXPIRE_SECONDS);
            if(!link.ok){r.error="Không tạo được link thanh toán: "+link.error;return r;}
            try(JsonUnitOfWork uow=JsonUnitOfWork.begin()){
                JsonObject current=null;for(JsonElement e:uow.table("payments")){JsonObject p=e.getAsJsonObject();if(num(p,"payment_id")==num(payment,"payment_id")){current=p;break;}}
                if(current==null||"PAID".equals(str(current,"payment_status"))){r.error="Trạng thái thanh toán đã thay đổi, vui lòng tải lại!";return r;}
                current.addProperty("payment_status","PENDING");
                current.addProperty("transaction_code",String.valueOf(code));uow.commit("Save PayOS transaction code order "+orderId);
            }
            r.url=link.checkoutUrl;
        }catch(Exception e){e.printStackTrace();r.error="Không tạo được link thanh toán, vui lòng thử lại!";}
        return r;
    }

    public int markPaid(String payosOrderCode,long amountPaid,String reference){
        int orderId=0,userId=0;String orderCode=null;
        try(JsonUnitOfWork uow=JsonUnitOfWork.begin()){
            JsonObject payment=null,order=null;
            for(JsonElement e:uow.table("payments")){JsonObject p=e.getAsJsonObject();if(METHOD_PAYOS.equals(str(p,"payment_method"))&&payosOrderCode.equals(str(p,"transaction_code"))){payment=p;break;}}
            if(payment==null)return NOT_FOUND;
            order=uow.find("orders","order_id",num(payment,"order_id"));if(order==null)return NOT_FOUND;
            orderId=num(order,"order_id");userId=num(order,"user_id");orderCode=str(order,"order_code");
            if("PAID".equals(str(payment,"payment_status")))return ALREADY_PAID;
            String st=str(order,"order_status");if(!"PENDING_PAYMENT".equals(st)&&!"PENDING".equals(st))return NOT_FOUND;
            BigDecimal required=payment.get("amount").getAsBigDecimal().setScale(0,RoundingMode.HALF_UP);
            if(BigDecimal.valueOf(amountPaid).compareTo(required)<0)return AMOUNT_MISMATCH;
            payment.addProperty("payment_status","PAID");payment.addProperty("paid_at",now());
            order.addProperty("order_status","CONFIRMED");order.add("expired_at",com.google.gson.JsonNull.INSTANCE);
            new OrderService().assignSerials(uow,orderId);
            uow.commit("PayOS mark paid order "+orderId);
        }catch(Exception e){e.printStackTrace();return ERROR;}
        System.out.println("[PayOS] Đã ghi nhận thanh toán orderCode="+payosOrderCode+" ref="+reference);
        if(userId>0)notifications.notifyOrder(userId,orderId,"Đơn hàng "+orderCode+" đã thanh toán thành công qua PayOS. Cảm ơn bạn!");
        return PAID_NOW;
    }

    public int handleWebhook(String body){
        if(!PayOSUtil.isConfigured())return 500;
        PayOSUtil.Webhook w=PayOSUtil.parseWebhook(body);if(!w.valid)return 400;if(!w.success)return 200;
        String code=w.data.get("orderCode");long amount=0;try{amount=Long.parseLong(w.data.get("amount"));}catch(Exception ignored){}
        return markPaid(code,amount,w.data.get("reference"))==ERROR?500:200;
    }
    private void markPaymentAttemptFailed(String transactionCode){
        try(JsonUnitOfWork uow=JsonUnitOfWork.begin()){
            boolean changed=false;
            for(JsonElement e:uow.table("payments")){
                JsonObject p=e.getAsJsonObject();
                if(METHOD_PAYOS.equals(str(p,"payment_method"))
                        &&transactionCode.equals(str(p,"transaction_code"))
                        &&"PENDING".equals(str(p,"payment_status"))){
                    p.addProperty("payment_status","FAILED");
                    p.addProperty("updated_at",now());
                    changed=true;
                    break;
                }
            }
            if(changed)uow.commit("Mark cancelled PayOS attempt "+transactionCode);
        }catch(Exception ex){ex.printStackTrace();}
    }

    public SyncResult syncByOrderCode(long orderCode){
        SyncResult s=new SyncResult();String code=String.valueOf(orderCode);
        try{for(JsonElement e:JsonTableAccess.rows("payments")){JsonObject p=e.getAsJsonObject();if(METHOD_PAYOS.equals(str(p,"payment_method"))&&code.equals(str(p,"transaction_code"))){s.orderId=num(p,"order_id");break;}}}catch(Exception e){e.printStackTrace();}
        if(s.orderId==null){s.error=true;s.message="Không tìm thấy giao dịch thanh toán này!";return s;}
        PayOSUtil.PaymentInfo info=PayOSUtil.getPaymentInfo(orderCode);
        if(!info.ok){s.error=true;s.message="Chưa xác minh được kết quả với PayOS.";return s;}
        if("PAID".equals(info.status)){
            int result=markPaid(code,info.amountPaid,info.reference);
            if(result==PAID_NOW||result==ALREADY_PAID){s.paid=true;s.message="Thanh toán thành công! Đơn hàng của bạn đã được ghi nhận.";}
            else{s.error=true;s.message="Chưa ghi nhận được đơn (mã lỗi "+result+").";}
        }else if("CANCELLED".equals(info.status)||"EXPIRED".equals(info.status)||"FAILED".equals(info.status)){
            markPaymentAttemptFailed(code);
            s.error=true;
            s.message="Bạn đã hủy hoặc phiên thanh toán đã hết hạn. Đơn hàng vẫn được giữ ở trạng thái chờ thanh toán; bạn có thể thanh toán lại trong thời gian giữ chỗ.";
        }else{
            s.error=true;
            s.message="PayOS chưa ghi nhận thanh toán ("+info.status+"). Đơn hàng vẫn đang chờ thanh toán.";
        }
        return s;
    }
    public boolean isPaidOnline(int orderId){
        try{for(JsonElement e:JsonTableAccess.rows("payments")){JsonObject p=e.getAsJsonObject();if(num(p,"order_id")==orderId&&METHOD_PAYOS.equals(str(p,"payment_method"))&&"PAID".equals(str(p,"payment_status")))return true;}}catch(Exception e){e.printStackTrace();}return false;
    }
    public void cancelOnlineLink(int orderId,String reason){
        if(!PayOSUtil.isConfigured())return;
        try{for(JsonElement e:JsonTableAccess.rows("payments")){JsonObject p=e.getAsJsonObject();String code=str(p,"transaction_code");if(num(p,"order_id")==orderId&&METHOD_PAYOS.equals(str(p,"payment_method"))&&!"PAID".equals(str(p,"payment_status"))&&code!=null&&code.matches("\\d+"))PayOSUtil.cancelPaymentLink(Long.parseLong(code),reason==null?"Huy don":reason.replaceAll("[^A-Za-z0-9 ]",""));}}catch(Exception e){e.printStackTrace();}
    }
    public String[] paymentInfo(int orderId){
        try{JsonObject best=null;for(JsonElement e:JsonTableAccess.rows("payments")){JsonObject p=e.getAsJsonObject();if(num(p,"order_id")!=orderId)continue;if(best==null||("PAID".equals(str(p,"payment_status"))&&! "PAID".equals(str(best,"payment_status")))||("PENDING".equals(str(p,"payment_status"))&&!"PAID".equals(str(best,"payment_status"))&&!"PENDING".equals(str(best,"payment_status"))))best=p;}return best==null?null:new String[]{str(best,"payment_method"),str(best,"payment_status")};}catch(Exception e){e.printStackTrace();return null;}
    }
}
