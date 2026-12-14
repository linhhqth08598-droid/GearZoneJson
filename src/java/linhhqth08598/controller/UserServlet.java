package linhhqth08598.controller;

import fourSome.model.ShippingAddresses;
import fourSome.model.Users;
import fourSome.util.Constants;
import linhhqth08598.service.UserService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.Part;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Base64;
import java.util.Locale;

/**
 * UC 8  - Cập nhật thông tin cá nhân
 * UC 9  - Cập nhật địa chỉ giao hàng (sổ địa chỉ)
 * UC 10 - Đổi ảnh đại diện
 */
@WebServlet(name = "UserServlet", urlPatterns = {"/user"})
@MultipartConfig(maxFileSize = 10 * 1024 * 1024, maxRequestSize = 12 * 1024 * 1024)
public class UserServlet extends HttpServlet {

    private static final int AVATAR_SIZE = 256; // ảnh đại diện được cắt vuông và thu về 256x256

    private final UserService userService = new UserService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String action = request.getParameter("action");
        if (action == null) action = "profile";

        // Khách chưa đăng nhập: chỉ dùng sổ địa chỉ tạm (cookie), các mục khác cần đăng nhập
        if (request.getSession().getAttribute("loggedUser") == null && "address".equals(action)) {
            request.setAttribute("addresses", fourSome.util.GuestData.addresses(request));
            request.setAttribute("guestMode", true);
            request.getRequestDispatcher("/views/linhhqth08598/user/address.jsp").forward(request, response);
            return;
        }

        Users loggedUser = currentUser(request, response);
        if (loggedUser == null) return;

        switch (action) {
            case "address":
                request.setAttribute("addresses", userService.getUserAddresses(loggedUser.getUserId()));
                request.getRequestDispatcher("/views/linhhqth08598/user/address.jsp").forward(request, response);
                break;
            case "profile":
            default:
                request.getRequestDispatcher("/views/linhhqth08598/user/profile.jsp").forward(request, response);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        response.setCharacterEncoding("UTF-8");

        String guestAction = request.getParameter("action");
        if (request.getSession().getAttribute("loggedUser") == null && guestAction != null
                && (guestAction.equals("saveAddress") || guestAction.equals("setDefaultAddress") || guestAction.equals("deleteAddress"))) {
            guestAddressPost(request, response, guestAction);
            return;
        }

        Users loggedUser = currentUser(request, response);
        if (loggedUser == null) return;
        HttpSession session = request.getSession();

        String action = request.getParameter("action");
        if (action == null) action = "";

        String redirectTo = "/user?action=profile";

        switch (action) {
            case "updateProfile": {
                String fullName = request.getParameter("fullName");
                String phone = request.getParameter("phone");
                String error = userService.updateProfile(loggedUser.getUserId(), fullName, phone);
                if (error == null) {
                    loggedUser.setFullName(fullName.trim());
                    String newPhone = phone == null || phone.trim().isEmpty() ? null : phone.trim();
                    if (newPhone == null ? loggedUser.getPhoneNumber() != null : !newPhone.equals(loggedUser.getPhoneNumber())) {
                        loggedUser.setIsPhoneVerified(false); // đổi số -> phải xác thực lại (UC 5)
                    }
                    loggedUser.setPhoneNumber(newPhone);
                    session.setAttribute("loggedUser", loggedUser);
                    session.setAttribute("message", "Cập nhật thông tin thành công.");
                } else {
                    session.setAttribute("error", error);
                }
                break;
            }

            case "sendPhoneOtp": {
                String err = userService.sendPhoneOtp(loggedUser.getUserId());
                if (err == null) {
                    session.setAttribute("message", "Đã gửi mã OTP xác thực số điện thoại tới email " + loggedUser.getEmail() + ". Mã có hiệu lực 5 phút.");
                    session.setAttribute("phoneOtpSent", Boolean.TRUE);
                } else {
                    session.setAttribute("error", err);
                }
                break;
            }

            case "verifyPhone": {
                String err = userService.verifyPhone(loggedUser.getUserId(), request.getParameter("otp"));
                if (err == null) {
                    loggedUser.setIsPhoneVerified(true);
                    session.setAttribute("loggedUser", loggedUser);
                    session.removeAttribute("phoneOtpSent");
                    session.setAttribute("message", "Xác thực số điện thoại thành công!");
                } else {
                    session.setAttribute("error", err);
                    session.setAttribute("phoneOtpSent", Boolean.TRUE);
                }
                break;
            }

            case "updateAvatar":
                handleAvatarUpload(request, session, loggedUser);
                break;

            case "removeAvatar":
                if (userService.updateAvatar(loggedUser.getUserId(), null) == null) {
                    loggedUser.setAvatarUrl(null);
                    session.setAttribute("loggedUser", loggedUser);
                    session.setAttribute("message", "Đã xóa ảnh đại diện.");
                } else {
                    session.setAttribute("error", "Không xóa được ảnh đại diện!");
                }
                break;

            case "saveAddress": {
                redirectTo = "/user?action=address";
                ShippingAddresses addr = new ShippingAddresses();
                String idParam = request.getParameter("addressId");
                addr.setUserId(loggedUser.getUserId());
                if (idParam != null && idParam.matches("\\d{1,9}")) addr.setAddressId(Integer.parseInt(idParam));
                addr.setRecipientName(request.getParameter("recipientName"));
                addr.setPhone(request.getParameter("phone"));
                addr.setProvince(request.getParameter("province"));
                // Cấp Quận/Huyện đã bãi bỏ từ 01/07/2025: không nhận tham số district (UserService lưu chuỗi rỗng)
                addr.setWard(request.getParameter("ward"));
                addr.setDetailedAddress(request.getParameter("detailedAddress"));
                String st = request.getParameter("streetName");
                addr.setStreetName(st == null || st.trim().isEmpty() ? null : st.trim());
                addr.setIsDefault(request.getParameter("isDefault") != null);

                boolean isNew = addr.getAddressId() == null;
                String error = userService.saveAddress(addr);
                if (isJsonRequest(request)) {
                    if (error != null) {
                        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                        writeJson(response, "{\"success\":false,\"error\":" + jsonString(error) + "}");
                    } else {
                        ShippingAddresses saved = null;
                        for (ShippingAddresses candidate : userService.getUserAddresses(loggedUser.getUserId())) {
                            if (candidate.getRecipientName() != null && candidate.getRecipientName().equals(addr.getRecipientName())
                                    && candidate.getPhone() != null && candidate.getPhone().equals(addr.getPhone())
                                    && candidate.getProvince() != null && candidate.getProvince().equals(addr.getProvince())
                                    && candidate.getWard() != null && candidate.getWard().equals(addr.getWard())
                                    && candidate.getDetailedAddress() != null && candidate.getDetailedAddress().equals(addr.getDetailedAddress())
                                    && java.util.Objects.equals(candidate.getStreetName(), addr.getStreetName())) {
                                saved = candidate;
                                if (addr.getAddressId() != null && java.util.Objects.equals(candidate.getAddressId(), addr.getAddressId())) break;
                            }
                        }
                        if (saved == null) {
                            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                            writeJson(response, "{\"success\":false,\"error\":\"Đã lưu nhưng không tải lại được địa chỉ. Vui lòng tải lại trang.\"}");
                        } else {
                            String json = "{\"success\":true,\"address\":{"
                                    + "\"addressId\":" + saved.getAddressId()
                                    + ",\"recipientName\":" + jsonString(saved.getRecipientName())
                                    + ",\"phone\":" + jsonString(saved.getPhone())
                                    + ",\"detailedAddress\":" + jsonString(saved.getDetailedAddress())
                                    + ",\"streetName\":" + jsonString(saved.getStreetName())
                                    + ",\"ward\":" + jsonString(saved.getWard())
                                    + ",\"province\":" + jsonString(saved.getProvince())
                                    + ",\"isDefault\":" + Boolean.TRUE.equals(saved.getIsDefault()) + "}}";
                            writeJson(response, json);
                        }
                    }
                    return;
                }
                if (error == null) {
                    session.setAttribute("message", isNew ? "Thêm địa chỉ thành công." : "Cập nhật địa chỉ thành công.");
                } else {
                    session.setAttribute("error", error);
                }
                break;
            }

            case "setDefaultAddress": {
                redirectTo = "/user?action=address";
                Integer id = parseId(addressIdParam(request));
                if (id != null && userService.setDefaultAddress(id, loggedUser.getUserId())) {
                    session.setAttribute("message", "Đã đặt làm địa chỉ mặc định.");
                } else {
                    session.setAttribute("error", "Không đặt được địa chỉ mặc định!");
                }
                break;
            }

            case "deleteAddress": {
                redirectTo = "/user?action=address";
                Integer id = parseId(addressIdParam(request));
                if (id != null && userService.deleteAddress(id, loggedUser.getUserId())) {
                    session.setAttribute("message", "Đã xóa địa chỉ.");
                } else {
                    session.setAttribute("error", "Không xóa được địa chỉ!");
                }
                break;
            }

            default:
                break;
        }
        response.sendRedirect(request.getContextPath() + redirectTo);
    }

    // =====================================================================
    /** Sổ địa chỉ tạm của khách trong cookie GZ_GUEST_ADDR (tối đa 5 địa chỉ). Đăng nhập thì tự gộp vào tài khoản. */
    private void guestAddressPost(HttpServletRequest request, HttpServletResponse response, String action) throws IOException {
        HttpSession session = request.getSession();
        java.util.List<ShippingAddresses> list = fourSome.util.GuestData.addresses(request);
        Integer id = parseId(addressIdParam(request));
        String error = null, ok = null;

        switch (action) {
            case "saveAddress": {
                String name = request.getParameter("recipientName");
                String phone = request.getParameter("phone");
                String province = request.getParameter("province");
                String ward = request.getParameter("ward");
                String detail = request.getParameter("detailedAddress");
                if (!fourSome.util.Validator.lengthBetween(name, 2, 100)) error = "Tên người nhận phải từ 2 đến 100 ký tự!";
                else if (!fourSome.util.Validator.isPhoneVN(phone)) error = "Số điện thoại người nhận không hợp lệ (VD: 0912345678 hoặc 0333588329)!";
                else if (!fourSome.util.Validator.lengthBetween(province, 1, 100)) error = "Vui lòng nhập Tỉnh / Thành phố!";
                else if (!fourSome.util.Validator.lengthBetween(ward, 1, 100)) error = "Vui lòng nhập Phường / Xã!";
                else if (!fourSome.util.Validator.lengthBetween(detail, 3, 255)) error = "Địa chỉ chi tiết phải từ 3 đến 255 ký tự!";
                if (error != null) break;

                ShippingAddresses a = new ShippingAddresses();
                a.setRecipientName(name.trim());
                a.setPhone(fourSome.util.Validator.normalizePhoneVN(phone));
                a.setProvince(province.trim());
                a.setWard(ward.trim());
                a.setDetailedAddress(fourSome.util.FormatUtil.cleanAddress(detail));
                String st = request.getParameter("streetName");
                a.setStreetName(st == null || st.trim().isEmpty() ? null : st.trim());
                boolean isNew = id == null;
                boolean makeDefault = request.getParameter("isDefault") != null || (isNew && list.isEmpty());
                a.setIsDefault(makeDefault);

                if (isNew) {
                    if (list.size() >= fourSome.util.GuestData.MAX_ADDR) {
                        error = "Chưa đăng nhập chỉ lưu tạm tối đa " + fourSome.util.GuestData.MAX_ADDR + " địa chỉ. Hãy đăng nhập để lưu thêm!";
                        break;
                    }
                    int next = 1;
                    for (ShippingAddresses x : list) next = Math.max(next, x.getAddressId() + 1);
                    a.setAddressId(next);
                    list.add(a);
                    ok = "Thêm địa chỉ thành công.";
                } else {
                    int idx = -1;
                    for (int i = 0; i < list.size(); i++) if (list.get(i).getAddressId().equals(id)) idx = i;
                    if (idx < 0) { error = "Không tìm thấy địa chỉ cần sửa!"; break; }
                    a.setAddressId(id);
                    if (!makeDefault) a.setIsDefault(Boolean.TRUE.equals(list.get(idx).getIsDefault()));
                    list.set(idx, a);
                    ok = "Cập nhật địa chỉ thành công.";
                }
                if (Boolean.TRUE.equals(a.getIsDefault())) {
                    for (ShippingAddresses x : list) if (x != a) x.setIsDefault(false);
                }
                break;
            }
            case "setDefaultAddress": {
                boolean found = false;
                for (ShippingAddresses x : list) {
                    boolean mine = id != null && x.getAddressId().equals(id);
                    x.setIsDefault(mine);
                    if (mine) found = true;
                }
                if (found) ok = "Đã đặt làm địa chỉ mặc định."; else error = "Không đặt được địa chỉ mặc định!";
                break;
            }
            case "deleteAddress": {
                boolean removed = id != null && list.removeIf(x -> x.getAddressId().equals(id));
                if (removed) {
                    boolean hasDefault = false;
                    for (ShippingAddresses x : list) if (Boolean.TRUE.equals(x.getIsDefault())) hasDefault = true;
                    if (!hasDefault && !list.isEmpty()) list.get(0).setIsDefault(true);
                    ok = "Đã xóa địa chỉ.";
                } else {
                    error = "Không xóa được địa chỉ!";
                }
                break;
            }
            default:
                break;
        }

        if (error == null) {
            fourSome.util.GuestData.saveAddresses(request, response, list);
            if (ok != null) session.setAttribute("message", ok);
        } else {
            session.setAttribute("error", error);
        }
        response.sendRedirect(request.getContextPath() + "/user?action=address");
    }

    private Users currentUser(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Users u = (Users) request.getSession().getAttribute("loggedUser");
        if (u == null) {
            response.sendRedirect(request.getContextPath() + "/auth?action=login");
        }
        return u;
    }

    /** JSP có thể gửi "addressId" hoặc "id". */
    private String addressIdParam(HttpServletRequest request) {
        String v = request.getParameter("addressId");
        return v != null ? v : request.getParameter("id");
    }

    private Integer parseId(String s) {
        return (s != null && s.matches("\\d{1,9}")) ? Integer.valueOf(s) : null;
    }

    /** Kiểm tra là ảnh thật, cắt vuông giữa, thu về 256x256, lưu dạng data URI JPEG (~20KB). */
    private boolean isJsonRequest(HttpServletRequest request) {
        String accept = request.getHeader("Accept");
        return accept != null && accept.toLowerCase(Locale.ROOT).contains("application/json");
    }

    private void writeJson(HttpServletResponse response, String body) throws IOException {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-store");
        response.getWriter().write(body);
    }

    private String jsonString(String value) {
        if (value == null) return "null";
        StringBuilder out = new StringBuilder("\"");
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '\\': out.append("\\\\"); break;
                case '"': out.append("\\\""); break;
                case '\n': out.append("\\n"); break;
                case '\r': out.append("\\r"); break;
                case '\t': out.append("\\t"); break;
                default:
                    if (c < 0x20) out.append(String.format("\\u%04x", (int) c));
                    else out.append(c);
            }
        }
        return out.append('"').toString();
    }

    private void handleAvatarUpload(HttpServletRequest request, HttpSession session, Users user)
            throws IOException, ServletException {
        Part filePart = request.getPart("avatar");
        if (filePart == null || filePart.getSize() == 0) {
            session.setAttribute("error", "Vui lòng chọn một ảnh!");
            return;
        }
        if (filePart.getSize() > Constants.MAX_IMAGE_SIZE) {
            session.setAttribute("error", "Ảnh quá lớn (tối đa 10MB)!");
            return;
        }

        String name = filePart.getSubmittedFileName() == null ? "" : filePart.getSubmittedFileName().toLowerCase(Locale.ROOT);
        boolean extOk = false;
        for (String ext : Constants.IMAGE_EXTENSIONS) {
            if (name.endsWith("." + ext)) { extOk = true; break; }
        }
        if (!extOk) {
            session.setAttribute("error", "Chỉ hỗ trợ ảnh JPG, PNG, WEBP hoặc GIF!");
            return;
        }

        BufferedImage src;
        try (InputStream in = filePart.getInputStream()) {
            src = ImageIO.read(in); // trả null nếu không phải ảnh thật / định dạng không hỗ trợ (vd. webp)
        }
        if (src == null) {
            session.setAttribute("error", "File không phải ảnh hợp lệ hoặc định dạng chưa được hỗ trợ (dùng JPG, PNG, GIF).");
            return;
        }

        int side = Math.min(src.getWidth(), src.getHeight());
        int x = (src.getWidth() - side) / 2;
        int y = (src.getHeight() - side) / 2;
        BufferedImage square = src.getSubimage(x, y, side, side);

        BufferedImage out = new BufferedImage(AVATAR_SIZE, AVATAR_SIZE, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setColor(Color.WHITE); // nền trắng cho ảnh PNG trong suốt
        g.fillRect(0, 0, AVATAR_SIZE, AVATAR_SIZE);
        g.drawImage(square, 0, 0, AVATAR_SIZE, AVATAR_SIZE, null);
        g.dispose();

        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        ImageIO.write(out, "jpg", bos);
        String dataUri = fourSome.util.ImageStorageService.upload("avatar", bos.toByteArray(), "image/jpeg");

        if (userService.updateAvatar(user.getUserId(), dataUri) == null) {
            Users refreshed = userService.getUserById(user.getUserId());
            if (refreshed != null) {
                session.setAttribute("loggedUser", refreshed);
            } else {
                user.setAvatarUrl(dataUri);
                session.setAttribute("loggedUser", user);
            }
            session.setAttribute("message", "Đổi ảnh đại diện thành công.");
        } else {
            session.setAttribute("error", "Không lưu được ảnh đại diện!");
        }
    }
}
