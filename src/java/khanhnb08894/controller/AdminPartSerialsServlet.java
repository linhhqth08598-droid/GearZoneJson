package khanhnb08894.controller;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import fourSome.util.JsonTableAccess;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;

@WebServlet(name = "AdminPartSerialsServlet", urlPatterns = {"/admin/part-serials"})
public class AdminPartSerialsServlet extends HttpServlet {
    private static final int PAGE_SIZE = 100;
    private static String str(JsonObject o,String k){return o==null||!o.has(k)||o.get(k).isJsonNull()?null:o.get(k).getAsString();}
    private static int num(JsonObject o,String k){return o==null||!o.has(k)||o.get(k).isJsonNull()?0:o.get(k).getAsInt();}
    private static String esc(String t){return t==null?"":t.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("'","&#39;").replace("\"","&quot;");}
    private static String badge(String s){switch(s==null?"":s){case "IN_STOCK":return "<span class='badge bg-success'>Trong kho</span>";case "SOLD":return "<span class='badge bg-primary'>Đã bán</span>";case "RETURNED":return "<span class='badge bg-warning text-dark'>Khách trả</span>";case "DEFECTIVE":return "<span class='badge bg-danger'>Lỗi / hỏng</span>";default:return "<span class='badge bg-secondary'>"+esc(s)+"</span>";}}
    private static Date date(String s){if(s==null)return null;try{return Date.from(java.time.Instant.parse(s));}catch(Exception e){try{return java.sql.Timestamp.valueOf(s.replace("T"," "));}catch(Exception x){return null;}}}
    @Override protected void doGet(HttpServletRequest request,HttpServletResponse response)throws ServletException,IOException{
        response.setContentType("text/html;charset=UTF-8"); request.setCharacterEncoding("UTF-8");
        int partId;try{partId=Integer.parseInt(request.getParameter("partId"));if(partId<=0)throw new Exception();}catch(Exception e){response.sendRedirect(request.getContextPath()+"/admin/inventory");return;}
        String status=request.getParameter("status");if(status!=null&&!status.matches("IN_STOCK|SOLD|RETURNED|DEFECTIVE"))status=null;
        String q=request.getParameter("q");if(q!=null){q=q.trim();if(q.isEmpty())q=null;}
        int page=1;try{page=Math.max(1,Integer.parseInt(request.getParameter("page")));}catch(Exception ignored){}
        String partName="Part #"+partId,sku="";int[] counts=new int[4];List<JsonObject> rows=new ArrayList<>();int total=0;
        try{
            for(JsonElement e:JsonTableAccess.rows("parts")){JsonObject p=e.getAsJsonObject();if(num(p,"part_id")==partId){partName=str(p,"part_name");sku=str(p,"product_code");break;}}
            for(JsonElement e:JsonTableAccess.rows("part_serials")){JsonObject s=e.getAsJsonObject();if(num(s,"part_id")!=partId)continue;String st=str(s,"status");if("IN_STOCK".equals(st))counts[0]++;else if("SOLD".equals(st))counts[1]++;else if("RETURNED".equals(st))counts[2]++;else if("DEFECTIVE".equals(st))counts[3]++;
                if(status!=null&&!status.equals(st))continue;String sn=str(s,"serial_number");if(q!=null&&(sn==null||!sn.toLowerCase().contains(q.toLowerCase())))continue;rows.add(s);}
            rows.sort(Comparator.comparing((JsonObject o)->str(o,"imported_at"),Comparator.nullsLast(String::compareTo)).thenComparingInt(o->num(o,"serial_id")));
            total=rows.size();
        }catch(Exception e){e.printStackTrace();}
        int pages=Math.max(1,(total+PAGE_SIZE-1)/PAGE_SIZE),from=Math.min(total,(page-1)*PAGE_SIZE),to=Math.min(total,from+PAGE_SIZE);
        SimpleDateFormat fmt=new SimpleDateFormat("dd/MM/yyyy HH:mm");StringBuilder html=new StringBuilder();
        try{
            for(JsonObject s:rows.subList(from,to)){
                String sn=str(s,"serial_number"),st=str(s,"status"),oc=null;
                if(sn!=null)for(JsonElement oe:JsonTableAccess.rows("order_items")){JsonObject oi=oe.getAsJsonObject();if(num(oi,"part_id")==partId){String csv=str(oi,"serial_number");if(csv!=null&&java.util.Arrays.stream(csv.split(",")).anyMatch(x->x.trim().equalsIgnoreCase(sn))){for(JsonElement ord:JsonTableAccess.rows("orders")){JsonObject o=ord.getAsJsonObject();if(num(o,"order_id")==num(oi,"order_id")){oc=str(o,"order_code");break;}}if(oc!=null)break;}}}
                Date dt=date(str(s,"imported_at"));
                html.append("<tr><td><code>").append(esc(sn)).append("</code></td><td>").append(badge(st)).append("</td><td>").append(dt==null?"":fmt.format(dt)).append("</td><td>").append(oc==null?"<span class='text-muted'>—</span>":"<b>#"+esc(oc)+"</b>").append("</td></tr>");
            }
        }catch(Exception e){html.append("<tr><td colspan='4' class='text-danger'>Không thể đọc dữ liệu JSON.</td></tr>");}
        String base=request.getContextPath()+"/admin/part-serials?partId="+partId+(status==null?"":"&status="+status)+(q==null?"":"&q="+java.net.URLEncoder.encode(q,java.nio.charset.StandardCharsets.UTF_8));
        try(PrintWriter out=response.getWriter()){
            request.getRequestDispatcher("/views/components/admin_header.jsp").include(request,response);request.getRequestDispatcher("/views/components/admin_sidebar.jsp").include(request,response);
            out.println("<div class='d-flex justify-content-between align-items-center mb-4'><h3>Serial của: "+esc(partName)+(sku==null?"":" <small class='text-muted'>("+esc(sku)+")</small>")+"</h3><a href='"+request.getContextPath()+"/admin/inventory' class='btn btn-outline-secondary'>Tồn kho</a></div>");
            String[][] tabs={{"","Tất cả",String.valueOf(counts[0]+counts[1]+counts[2]+counts[3]),"dark"},{"IN_STOCK","Trong kho",String.valueOf(counts[0]),"success"},{"SOLD","Đã bán",String.valueOf(counts[1]),"primary"},{"RETURNED","Khách trả",String.valueOf(counts[2]),"warning"},{"DEFECTIVE","Lỗi / hỏng",String.valueOf(counts[3]),"danger"}};
            out.println("<div class='d-flex flex-wrap gap-2 mb-3'>");for(String[] t:tabs)out.println("<a class='btn btn-"+(t[0].equals(status==null?"":status)?"":"outline-")+t[3]+"' href='"+request.getContextPath()+"/admin/part-serials?partId="+partId+(t[0].isEmpty()?"":"&status="+t[0])+"'>"+t[1]+" <span class='badge bg-light text-dark'>"+t[2]+"</span></a>");out.println("</div>");
            out.println("<form class='row g-2 mb-3' method='GET' action='"+request.getContextPath()+"/admin/part-serials'><input type='hidden' name='partId' value='"+partId+"'>"+(status==null?"":"<input type='hidden' name='status' value='"+status+"'>")+"<div class='col-md-4'><input name='q' value='"+esc(q)+"' class='form-control' placeholder='Tìm mã Serial...'></div><div class='col-auto'><button class='btn btn-primary'>Tìm</button></div></form>");
            out.println("<div class='card shadow-sm border-0 rounded-4'><div class='card-body p-4'><div class='table-responsive'><table class='table table-hover align-middle'><thead class='table-light'><tr><th>Số Serial</th><th>Trạng thái</th><th>Ngày nhập kho</th><th>Đơn hàng đã bán</th></tr></thead><tbody>"+(html.length()==0?"<tr><td colspan='4' class='text-center text-muted py-4'>Không có Serial nào.</td></tr>":html)+"</tbody></table></div>");
            out.println("<div class='d-flex justify-content-between'><span class='text-muted small'>Tổng "+total+" Serial · Trang "+page+"/"+pages+"</span><div>"+(page>1?"<a class='btn btn-sm btn-outline-secondary me-1' href='"+base+"&page="+(page-1)+"'>Trước</a>":"")+(page<pages?"<a class='btn btn-sm btn-outline-secondary' href='"+base+"&page="+(page+1)+"'>Sau</a>":"")+"</div></div></div></div>");
            request.getRequestDispatcher("/views/components/footer.jsp").include(request,response);
        }
    }
}