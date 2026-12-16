package linhhqth08598.controller;

import fourSome.model.Users;
import fourSome.util.Validator;
import fourSome.util.RememberMeToken;
import linhhqth08598.dao.RolePermissionsDAO;
import linhhqth08598.dao.UserRolesDAO;
import linhhqth08598.service.AuthService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

@WebServlet(name = "AuthServlet", urlPatterns = {"/auth"})
public class AuthServlet extends HttpServlet {

    private AuthService authService = new AuthService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String action = request.getParameter("action");
        if (action == null) {
            action = "login";
        }

        switch (action) {
            case "logout":
                // GET không được phép đăng xuất; chỉ POST từ thao tác chủ động của người dùng mới logout.
                response.sendRedirect(request.getContextPath() + "/home");
                break;
            case "login":
                captureReturnUrlIfNeeded(request);
                request.getRequestDispatcher("/views/linhhqth08598/auth/login.jsp").forward(request, response);
                break;
            case "register":
                request.getRequestDispatcher("/views/linhhqth08598/auth/register.jsp").forward(request, response);
                break;
            case "forget":
                request.getRequestDispatcher("/views/linhhqth08598/auth/forgetPW.jsp").forward(request, response);
                break;
            case "verify":
                String vEmail = request.getParameter("email");
                if (vEmail == null || vEmail.trim().isEmpty()) {
                    vEmail = (String) request.getSession().getAttribute("verify_email");
                }
                request.setAttribute("email", vEmail);

                Object vExpiry = request.getSession().getAttribute("otp_expiry");
                if (vExpiry != null) {
                    request.setAttribute("expiresAt", vExpiry);
                } else {
                    java.sql.Timestamp dbExpiry = authService.getOTPExpiry(vEmail, "EMAIL");
                    if (dbExpiry != null) {
                        request.setAttribute("expiresAt", dbExpiry.getTime());
                    } else {
                        request.setAttribute("expiresAt", 0);
                    }
                }
                request.setAttribute("serverTime", System.currentTimeMillis());
                request.getRequestDispatcher("/views/linhhqth08598/auth/verifyOTP.jsp").forward(request, response);
                break;
            case "reset":
                String email = request.getParameter("email");
                if (email == null || email.trim().isEmpty()) {
                    email = (String) request.getSession().getAttribute("reset_email");
                }
                request.setAttribute("email", email);

                Object expiry = request.getSession().getAttribute("otp_expiry");
                if (expiry != null) {
                    request.setAttribute("expiresAt", expiry);
                } else {
                    java.sql.Timestamp dbExpiry = authService.getOTPExpiry(email, "RECOVERY");
                    if (dbExpiry != null) {
                        request.setAttribute("expiresAt", dbExpiry.getTime());
                    } else {
                        request.setAttribute("expiresAt", 0);
                    }
                }
                request.setAttribute("serverTime", System.currentTimeMillis());
                request.getRequestDispatcher("/views/linhhqth08598/auth/resetPW.jsp").forward(request, response);
                break;
            // GET không thực hiện logout; chỉ POST từ nút Đăng xuất mới xóa phiên.

            default:
                response.sendRedirect(request.getContextPath() + "/auth?action=login");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        response.setCharacterEncoding("UTF-8");

        String action = request.getParameter("action");
        if (action == null) {
            action = "login";
        }

        switch (action) {
            case "logout":
                RememberMeToken.clearCookie(request, response);
                HttpSession logoutSession = request.getSession(false);
                if (logoutSession != null) {
                    logoutSession.invalidate();
                }
                response.sendRedirect(request.getContextPath() + "/auth?action=login");
                break;
            case "login":
                handleLogin(request, response);
                break;
            case "register":
                handleRegister(request, response);
                break;
            case "verify":
                handleVerify(request, response);
                break;
            case "resendVerify":
                handleResendVerify(request, response);
                break; // THÊM DÒNG NÀY
            case "forget":
                handleForgetPassword(request, response);
                break;
            case "reset":
                handleResetPassword(request, response);
                break;
            default:
                response.sendRedirect(request.getContextPath() + "/auth?action=login");
        }
    }

    private void handleLogin(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        String email = request.getParameter("email");
        String password = request.getParameter("password");
        Users user = authService.login(email, password);

        if (user != null) {
            if (!user.getIsEmailVerified()) {
                // XÓA SESSION CŨ
                request.getSession().removeAttribute("otp_expiry");

                authService.sendVerificationOTP(email);
                request.getSession().setAttribute("verify_email", email);
                request.getSession().setAttribute("message", "Tài khoản chưa xác thực. Vui lòng nhập mã OTP vừa được gửi!");

                java.sql.Timestamp expiry = authService.getOTPExpiry(email, "EMAIL");
                if (expiry != null) {
                    request.getSession().setAttribute("otp_expiry", expiry.getTime());
                }

                response.sendRedirect(request.getContextPath() + "/auth?action=verify&email=" + email + "&t=" + System.currentTimeMillis());
                return;
            }
            // Đăng nhập thành công
            HttpSession session = request.getSession();
            // Chống session fixation và giữ nguyên dữ liệu khách đang nằm trong session.
            request.changeSessionId();
            session.setMaxInactiveInterval(30 * 24 * 60 * 60);
            dungntth08581.service.CartService cartService = new dungntth08581.service.CartService();
            java.util.Map<Integer, Integer> guestCart = cartService.getGuestCartMap(request, session, false);
            if (!guestCart.isEmpty()) {
                cartService.mergeGuestCartToUser(user.getUserId(), guestCart);
                session.removeAttribute("guestCart");
                cartService.writeGuestCartToCookie(request, response, java.util.Collections.emptyMap());
            }
            // Gộp dữ liệu tạm của khách (yêu thích, theo dõi giá, địa chỉ, đơn hàng, cấu hình PC) vào tài khoản rồi xóa cookie
            new linhhqth08598.service.GuestMergeService().mergeAll(request, response, user.getUserId());
            session.setAttribute("loggedUser", user);
            session.setAttribute("cartCount", cartService.countLines(user.getUserId()));
            // Lưu vai trò + quyền ngay khi đăng nhập để header/sidebar biết tài khoản nào là admin
            // (trước đây chỉ được nạp khi vào /admin/*)
            session.setAttribute("userRoles", new UserRolesDAO().getRoleCodesByUserId(user.getUserId()));
            session.setAttribute("userPermissions", new RolePermissionsDAO().getPermissionCodesByUserId(user.getUserId()));
            // Cookie ký số, HttpOnly; tồn tại qua session timeout và redeploy.
            RememberMeToken.writeCookie(request, response, user);

            String redirectUrl = (String) session.getAttribute("redirectAfterLogin");
            if (redirectUrl != null) {
                session.removeAttribute("redirectAfterLogin");
                response.sendRedirect(redirectUrl);
            } else {
                response.sendRedirect(request.getContextPath() + "/home");
            }
        } else {
            request.setAttribute("error", "Email hoặc mật khẩu không chính xác, hoặc tài khoản bị khóa!");
            request.setAttribute("email", email);
            request.getRequestDispatcher("/views/linhhqth08598/auth/login.jsp").forward(request, response);
        }
    }

    private void captureReturnUrlIfNeeded(HttpServletRequest request) {
        HttpSession session = request.getSession();
        if (session.getAttribute("redirectAfterLogin") != null) {
            return;
        }
        String explicitNext = request.getParameter("next");
        if (explicitNext != null && !explicitNext.trim().isEmpty()) {
            String safe = sanitizeInternalRedirect(request, explicitNext.trim());
            if (safe != null) {
                session.setAttribute("redirectAfterLogin", safe);
                return;
            }
        }
        String referer = request.getHeader("Referer");
        if (referer != null && !referer.trim().isEmpty()) {
            try {
                java.net.URI refUri = java.net.URI.create(referer.trim());
                String rawPath = refUri.getRawPath();
                String ctx = request.getContextPath();
                if (rawPath != null && (ctx == null || ctx.isEmpty() || rawPath.startsWith(ctx + "/"))) {
                    String candidate = rawPath + (refUri.getRawQuery() != null ? "?" + refUri.getRawQuery() : "");
                    String safe = sanitizeInternalRedirect(request, candidate);
                    if (safe != null) {
                        session.setAttribute("redirectAfterLogin", safe);
                    }
                }
            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    private String sanitizeInternalRedirect(HttpServletRequest request, String candidate) {
        if (candidate == null || candidate.isBlank()) {
            return null;
        }
        if (candidate.startsWith("http://") || candidate.startsWith("https://") || candidate.startsWith("//")) {
            return null;
        }
        String ctx = request.getContextPath() == null ? "" : request.getContextPath();
        String pathOnly = candidate.split("\\?")[0];
        if (!ctx.isEmpty() && !pathOnly.startsWith(ctx + "/")) {
            return null;
        }
        if (pathOnly.endsWith("/auth") || pathOnly.endsWith("/auth/")) {
            return null;
        }
        return candidate;
    }

    private void handleRegister(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        String email = request.getParameter("email");
        String phone = request.getParameter("phone");
        String password = request.getParameter("password");
        String fullName = request.getParameter("fullName");

        String error = authService.register(email, phone, password, fullName);

        if (error == null) {
            authService.sendVerificationOTP(email);
            request.getSession().setAttribute("verify_email", email);
            request.getSession().setAttribute("message", "Đăng ký thành công! Vui lòng kiểm tra email để nhận mã xác thực.");

            java.sql.Timestamp expiry = authService.getOTPExpiry(email, "EMAIL");
            if (expiry != null) {
                request.getSession().setAttribute("otp_expiry", expiry.getTime());
            }

            response.sendRedirect(request.getContextPath() + "/auth?action=verify");
        } else {
            request.setAttribute("error", error);
            request.setAttribute("email", email);
            request.setAttribute("phone", phone);
            request.setAttribute("fullName", fullName);
            request.getRequestDispatcher("/views/linhhqth08598/auth/register.jsp").forward(request, response);
        }
    }

    private void handleVerify(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        String email = request.getParameter("email");
        if (email == null || email.trim().isEmpty()) {
            email = (String) request.getSession().getAttribute("verify_email");
        }
        String otp = request.getParameter("otp");

        if (otp == null || otp.trim().isEmpty() || otp.length() < 6) {
            request.setAttribute("error", "Vui lòng nhập đầy đủ 6 số mã OTP!");
            request.setAttribute("email", email);
            request.getRequestDispatcher("/views/linhhqth08598/auth/verifyOTP.jsp").forward(request, response);
            return;
        }

        String error = authService.verifyAccount(email, otp);
        if (error == null) {
            request.getSession().removeAttribute("verify_email");
            request.getSession().removeAttribute("otp_expiry");
            request.getSession().setAttribute("message", "Xác thực tài khoản thành công! Vui lòng đăng nhập.");
            response.sendRedirect(request.getContextPath() + "/auth?action=login");
        } else {
            request.setAttribute("error", error);
            request.setAttribute("email", email);
            request.getRequestDispatcher("/views/linhhqth08598/auth/verifyOTP.jsp").forward(request, response);
        }
    }

    private void handleResendVerify(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        String email = request.getParameter("email");
        if (email == null || email.trim().isEmpty()) {
            email = (String) request.getSession().getAttribute("verify_email");
        }

        // XÓA SẠCH SESSION CŨ TRƯỚC KHI GỬI
        request.getSession().removeAttribute("otp_expiry");

        String error = authService.sendVerificationOTP(email);

        if (error == null) {
            java.sql.Timestamp expiry = authService.getOTPExpiry(email, "EMAIL");
            if (expiry != null) {
                request.getSession().setAttribute("otp_expiry", expiry.getTime());
            }
            request.getSession().setAttribute("message", "Đã gửi lại mã xác thực! Vui lòng kiểm tra email.");

            response.setContentType("text/html;charset=UTF-8");
            response.getWriter().println("<script>");
            response.getWriter().println("sessionStorage.removeItem('resendStartTime');");
            response.getWriter().println("window.location.href='" + request.getContextPath() + "/auth?action=verify&email=" + email + "&t=" + System.currentTimeMillis() + "';"); // Thêm &t=... để ép trình duyệt không dùng cache
            response.getWriter().println("</script>");
        } else {
            request.setAttribute("error", error);
            request.setAttribute("email", email);
            request.getRequestDispatcher("/views/linhhqth08598/auth/verifyOTP.jsp").forward(request, response);
        }
    }

    private void handleForgetPassword(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        String email = request.getParameter("email");
        java.util.Map<String, Object> result = authService.forgotPassword(email);

        if (result.get("error") == null) {
            request.getSession().setAttribute("reset_email", email);
            request.getSession().setAttribute("otp_expiry", result.get("expiresAt"));

            response.setContentType("text/html;charset=UTF-8");
            response.getWriter().println("<script>");
            response.getWriter().println("sessionStorage.removeItem('resendStartTime');");
            response.getWriter().println("window.location.href='" + request.getContextPath() + "/auth?action=reset';");
            response.getWriter().println("</script>");
        } else {
            request.setAttribute("error", result.get("error"));
            request.getRequestDispatcher("/views/linhhqth08598/auth/forgetPW.jsp").forward(request, response);
        }
    }

    private void handleResetPassword(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        String email = request.getParameter("email");
        if (email == null || email.trim().isEmpty()) {
            email = (String) request.getSession().getAttribute("reset_email");
        }

        String otp = request.getParameter("otp");
        String newPassword = request.getParameter("newPassword");
        String confirmNewPassword = request.getParameter("confirmNewPassword");

        String error = null;
        if (otp == null || !otp.matches("\\d{6}")) {
            error = "Vui lòng nhập đúng mã OTP gồm 6 chữ số!";
        } else if (!Validator.isStrongPassword(newPassword)) {
            error = "Mật khẩu mới phải có ít nhất 8 ký tự, gồm chữ hoa, chữ thường và chữ số.";
        } else if (!java.util.Objects.equals(newPassword, confirmNewPassword)) {
            error = "Mật khẩu xác nhận không khớp!";
        } else {
            error = authService.resetPassword(email, otp, newPassword);
        }

        if (error == null) {
            request.getSession().removeAttribute("reset_email");
            request.getSession().removeAttribute("otp_expiry");

            request.getSession().setAttribute("message", "Đặt lại mật khẩu thành công! Vui lòng đăng nhập.");
            response.sendRedirect(request.getContextPath() + "/auth?action=login");
        } else {
            request.setAttribute("error", error);
            request.setAttribute("email", email);

            Object expiry = request.getSession().getAttribute("otp_expiry");
            if (expiry != null) {
                request.setAttribute("expiresAt", expiry);
            } else {
                java.sql.Timestamp dbExpiry = authService.getOTPExpiry(email, "RECOVERY");
                if (dbExpiry != null) {
                    request.setAttribute("expiresAt", dbExpiry.getTime());
                } else {
                    request.setAttribute("expiresAt", 0);
                }
            }
            request.getRequestDispatcher("/views/linhhqth08598/auth/resetPW.jsp").forward(request, response);
        }
    }
}
