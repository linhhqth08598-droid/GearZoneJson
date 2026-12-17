package fourSome.util;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.Multipart;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.SendFailedException;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeBodyPart;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

public class EmailUtil {

    private static final long STALE_AFTER_MS = 45_000L;
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss.SSS");
    private static final Object TRANSPORT_LOCK = new Object();

    private static final ThreadLocal<String> THREAD_LAST_ERROR = ThreadLocal.withInitial(() -> "");
    private static volatile String backgroundLastError = "";

    private static String senderEmail = "";
    private static String senderAppPassword = "";
    private static String senderName = "GearZone Support";
    private static String smtpHost = "smtp.gmail.com";
    private static int smtpPort = 587;
    private static String resendApiKey = "";
    private static String resendFrom = "";

    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    private static volatile Session mailSession;
    private static Transport sharedTransport;
    private static long transportLastUsedMs;

    private static final ThreadPoolExecutor MAIL_EXECUTOR = new ThreadPoolExecutor(
            1, 1, 0L, TimeUnit.MILLISECONDS,
            new LinkedBlockingQueue<>(500),
            r -> {
                Thread t = new Thread(r, "gearzone-mail");
                t.setDaemon(true);
                return t;
            });

    static {
        System.setProperty("java.net.preferIPv4Stack", "true");
        loadConfigFromClasspath();
    }

    private static void loadConfigFromClasspath() {
        try (InputStream is = EmailUtil.class.getClassLoader().getResourceAsStream("email.properties")) {
            if (is != null) {
                Properties config = new Properties();
                config.load(new InputStreamReader(is, StandardCharsets.UTF_8));
                resendApiKey = config.getProperty("mail.resend.apikey", "").trim();
                resendFrom = config.getProperty("mail.resend.from", "").trim();
                configure(
                        config.getProperty("mail.sender.email", ""),
                        config.getProperty("mail.sender.password", ""),
                        config.getProperty("mail.smtp.host", "smtp.gmail.com"),
                        parsePort(config.getProperty("mail.smtp.port", "587")),
                        config.getProperty("mail.sender.name", "GearZone Support")
                );
            } else {
                System.err.println("[EMAIL] Không tìm thấy file email.properties trong classpath!");
            }
        } catch (Exception e) {
            System.err.println("[EMAIL] Lỗi khi đọc file email.properties: " + e.getMessage());
            e.printStackTrace();
        }

        // Environment variables take precedence so production can keep secrets outside Git.
        String envApiKey = System.getenv("RESEND_API_KEY");
        String envFrom = System.getenv("RESEND_FROM");
        if (envApiKey != null && !envApiKey.isBlank()) {
            resendApiKey = envApiKey.trim();
        }
        if (envFrom != null && !envFrom.isBlank()) {
            resendFrom = envFrom.trim();
        }
    }

    private static int parsePort(String raw) {
        try {
            int p = Integer.parseInt(raw.trim());
            return p > 0 ? p : 587;
        } catch (Exception e) {
            return 587;
        }
    }

    public static void configure(String email, String appPassword, String host, Integer port, String displayName) {
        synchronized (TRANSPORT_LOCK) {
            senderEmail = email == null ? "" : email.trim();
            senderAppPassword = appPassword == null ? "" : appPassword.replace(" ", "");
            if (host != null && !host.isBlank()) {
                smtpHost = host.trim();
            }
            if (port != null && port > 0) {
                smtpPort = port;
            }
            if (displayName != null && !displayName.isBlank()) {
                senderName = displayName.trim();
            }
            mailSession = null;
            closeTransportQuietly();
        }
        THREAD_LAST_ERROR.set("");
    }

    public static boolean isConfigured() {
        if (!resendApiKey.isEmpty()) {
            return true;
        }
        return !senderEmail.isEmpty() && !senderAppPassword.isEmpty();
    }

    public static String getLastError() {
        String localErr = THREAD_LAST_ERROR.get();
        return (localErr != null && !localErr.isEmpty()) ? localErr : backgroundLastError;
    }

    public static void sendAsync(String toEmail, String subject, String htmlBody) {
        sendAsync(toEmail, subject, htmlBody, true, null);
    }

    public static boolean sendAsync(String toEmail, String subject, String content, boolean html, List<String> attachments) {
        if (!isConfigured()) {
            String msg = "Chưa cấu hình hộp thư gửi mail trong email.properties.";
            THREAD_LAST_ERROR.set(msg);
            System.out.println("[EMAIL - CHƯA CẤU HÌNH] Tới: " + toEmail + " | " + subject);
            return false;
        }
        final List<String> files = attachments == null ? List.of() : List.copyOf(attachments);
        try {
            MAIL_EXECUTOR.execute(() -> {
                String err = doSend(toEmail, subject, content, html, files);
                backgroundLastError = (err == null) ? "" : err;
            });
            return true;
        } catch (RejectedExecutionException ex) {
            String err = "Hàng đợi gửi email đang đầy (500 thư chờ). Vui lòng thử lại sau.";
            THREAD_LAST_ERROR.set(err);
            System.err.println("[EMAIL] " + err);
            return false;
        }
    }

    public static boolean send(String toEmail, String subject, String htmlBody) {
        return send(toEmail, subject, htmlBody, true, null);
    }

    public static boolean send(String toEmail, String subject, String content, boolean html, List<String> attachments) {
        String err = doSend(toEmail, subject, content, html, attachments);
        THREAD_LAST_ERROR.set(err == null ? "" : err);
        return err == null;
    }

    private static String doSend(String toEmail, String subject, String content, boolean html, List<String> attachments) {
        if (GitHubConfig.isLocalQaEnabled()) {
            THREAD_LAST_ERROR.set("");
            System.out.println("[LOCAL_QA] Email suppressed (local-only): " + subject);
            return null;
        }
        if (!isConfigured()) {
            System.out.println("[EMAIL - CHƯA CẤU HÌNH] Tới: " + toEmail + " | " + subject);
            return null;
        }
        // Chuẩn hóa mọi email HTML qua cùng một khung thương hiệu GearZone.
        // Bỏ qua nếu nội dung đã được bọc để tránh lồng template hai lần.
        if (html) {
            content = wrapBrandedEmail(subject, content);
        }
        long start = System.currentTimeMillis();
        String startTime = LocalDateTime.now().format(TIME_FORMATTER);
        System.out.println("[EMAIL - " + startTime + "] Bắt đầu gửi tới " + toEmail + "...");

        if (!resendApiKey.isEmpty()) {
            try {
                sendViaResendApi(toEmail, subject, content, html, attachments);
                long elapsed = System.currentTimeMillis() - start;
                String endTime = LocalDateTime.now().format(TIME_FORMATTER);
                System.out.println("[EMAIL - " + endTime + "] Đã gửi qua Resend API tới " + toEmail + " (Mất: " + elapsed + " ms)");
                return null;
            } catch (Exception e) {
                long elapsed = System.currentTimeMillis() - start;
                String err = e.getMessage() == null ? e.toString() : e.getMessage();
                System.err.println("[EMAIL - LỖI RESEND] Gửi thất bại tới " + toEmail + " sau " + elapsed + " ms: " + err);
                e.printStackTrace();
                return err;
            }
        }

        synchronized (TRANSPORT_LOCK) {
            try {
                MimeMessage message = buildMessage(toEmail, subject, content, html, attachments);
                try {
                    sendOnce(message);
                } catch (SendFailedException badRecipient) {
                    throw badRecipient;
                } catch (MessagingException staleOrDropped) {
                    closeTransportQuietly();
                    MimeMessage retryMessage = buildMessage(toEmail, subject, content, html, attachments);
                    sendOnce(retryMessage);
                }
                long elapsed = System.currentTimeMillis() - start;
                String endTime = LocalDateTime.now().format(TIME_FORMATTER);
                System.out.println("[EMAIL - " + endTime + "] Đã gửi tới " + toEmail + " (Mất: " + elapsed + " ms)");
                return null;
            } catch (Exception e) {
                long elapsed = System.currentTimeMillis() - start;
                String err = e.getMessage() == null ? e.toString() : e.getMessage();
                System.err.println("[EMAIL - LỖI] Gửi thất bại tới " + toEmail + " sau " + elapsed + " ms: " + err);
                e.printStackTrace();
                return err;
            }
        }
    }

    private static void sendViaResendApi(String toEmail, String subject, String content, boolean html, List<String> attachments)
            throws Exception {
        JsonObject payload = new JsonObject();

        String displayName = senderName.isEmpty() ? "GearZone Support" : senderName;
        String fromAddr = resendFrom.isEmpty() ? "onboarding@resend.dev" : resendFrom;
        payload.addProperty("from", displayName + " <" + fromAddr + ">");

        JsonArray toArray = new JsonArray();
        for (String addr : toEmail.split(",")) {
            String trimmed = addr.trim();
            if (!trimmed.isEmpty()) {
                toArray.add(trimmed);
            }
        }
        payload.add("to", toArray);
        payload.addProperty("subject", subject);
        if (html) {
            payload.addProperty("html", content == null ? "" : content);
            payload.addProperty("text", htmlToText(content));
        } else {
            payload.addProperty("text", content == null ? "" : content);
        }
        if (attachments != null && !attachments.isEmpty()) {
            JsonArray attArray = new JsonArray();
            for (String path : attachments) {
                if (path == null || path.isBlank()) {
                    continue;
                }
                File f = new File(path);
                if (!f.isFile()) {
                    continue;
                }
                byte[] bytes = Files.readAllBytes(f.toPath());
                JsonObject att = new JsonObject();
                att.addProperty("filename", f.getName());
                att.addProperty("content", Base64.getEncoder().encodeToString(bytes));
                attArray.add(att);
            }
            if (!attArray.isEmpty()) {
                payload.add("attachments", attArray);
            }
        }
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://api.resend.com/emails"))
                .header("Authorization", "Bearer " + resendApiKey)
                .header("Content-Type", "application/json; charset=UTF-8")
                .timeout(Duration.ofSeconds(15))
                .POST(HttpRequest.BodyPublishers.ofString(payload.toString(), StandardCharsets.UTF_8))
                .build();
        HttpResponse response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new RuntimeException("Resend HTTP " + response.statusCode() + ": " + response.body());
        }
    }

    private static void sendOnce(MimeMessage msg) throws MessagingException {
        ensureConnected();
        sharedTransport.sendMessage(msg, msg.getAllRecipients());
        transportLastUsedMs = System.currentTimeMillis();
    }

    private static void ensureConnected() throws MessagingException {
        long now = System.currentTimeMillis();
        if (sharedTransport != null && sharedTransport.isConnected() && (now - transportLastUsedMs) > STALE_AFTER_MS) {
            closeTransportQuietly();
        }
        if (sharedTransport == null || !sharedTransport.isConnected()) {
            Session s = getOrCreateSession();
            sharedTransport = s.getTransport("smtp");
            sharedTransport.connect(smtpHost, smtpPort, senderEmail, senderAppPassword);
            transportLastUsedMs = System.currentTimeMillis();
        }
    }

    private static Session getOrCreateSession() {
        Session current = mailSession;
        if (current != null) {
            return current;
        }
        Properties props = new Properties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.host", smtpHost);
        props.put("mail.smtp.port", String.valueOf(smtpPort));
        props.put("mail.smtp.localhost", "localhost");
        props.put("mail.from", senderEmail);
        props.put("mail.smtp.connectiontimeout", "10000");
        props.put("mail.smtp.timeout", "15000");
        props.put("mail.smtp.writetimeout", "15000");
        if (smtpPort == 465) {
            props.put("mail.smtp.ssl.enable", "true");
            props.put("mail.smtp.socketFactory.port", "465");
            props.put("mail.smtp.socketFactory.class", "javax.net.ssl.SSLSocketFactory");
        } else {
            props.put("mail.smtp.starttls.enable", "true");
        }
        final String u = senderEmail;
        final String pw = senderAppPassword;
        Session created = Session.getInstance(props, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(u, pw);
            }
        });
        mailSession = created;
        return created;
    }

    private static MimeMessage buildMessage(String toEmail, String subject, String content, boolean html, List<String> attachments)
            throws Exception {
        MimeMessage message = new MimeMessage(getOrCreateSession());
        try {
            message.setFrom(new InternetAddress(senderEmail, senderName.isEmpty() ? senderEmail : senderName, "UTF-8"));
        } catch (Exception e) {
            message.setFrom(new InternetAddress(senderEmail));
        }
        message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(toEmail));
        message.setSubject(subject, "UTF-8");
        Multipart bodyPartContainer = null;
        if (html) {
            MimeMultipart alt = new MimeMultipart("alternative");
            MimeBodyPart plainPart = new MimeBodyPart();
            plainPart.setText(htmlToText(content), "UTF-8");
            MimeBodyPart htmlPart = new MimeBodyPart();
            htmlPart.setContent(content, "text/html; charset=UTF-8");
            alt.addBodyPart(plainPart);
            alt.addBodyPart(htmlPart);
            bodyPartContainer = alt;
        }
        boolean hasFiles = false;
        MimeMultipart mixed = new MimeMultipart("mixed");
        if (attachments != null) {
            for (String path : attachments) {
                if (path == null || path.isBlank()) {
                    continue;
                }
                File f = new File(path);
                if (!f.isFile()) {
                    continue;
                }
                MimeBodyPart attachPart = new MimeBodyPart();
                attachPart.attachFile(f);
                mixed.addBodyPart(attachPart);
                hasFiles = true;
            }
        }
        if (!hasFiles) {
            if (html && bodyPartContainer != null) {
                message.setContent(bodyPartContainer);
            } else {
                message.setText(content == null ? "" : content, "UTF-8");
            }
        } else {
            MimeBodyPart mainBody = new MimeBodyPart();
            if (html && bodyPartContainer != null) {
                mainBody.setContent(bodyPartContainer);
            } else {
                mainBody.setText(content == null ? "" : content, "UTF-8");
            }
            mixed.addBodyPart(mainBody, 0);
            message.setContent(mixed);
        }
        message.saveChanges();
        return message;
    }

    static String htmlToText(String html) {
        if (html == null) {
            return "";
        }
        String text = html.replaceAll("(?is)<(script|style|head)[^>]*>.*?</\\1>", " ")
                .replaceAll("(?i)<br\\s*/?>|</(p|div|tr|h[1-6]|li)>", "\n")
                .replaceAll("(?i)</t[dh]>", "  ")
                .replaceAll("<[^>]+>", "")
                .replace("&nbsp;", " ")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace("&copy;", "(c)");
        return text.replaceAll("[ \\t]+", " ")
                .replaceAll("(?m)^ +| +$", "")
                .replaceAll("\\n{3,}", "\\n\\n")
                .trim();
    }

    private static void closeTransportQuietly() {
        try {
            if (sharedTransport != null) {
                sharedTransport.close();
            }
        } catch (Exception ignored) {
        }
        sharedTransport = null;
    }

    /**
     * Khung email HTML dùng chung cho toàn hệ thống: OTP, đơn hàng, khuyến mãi...
     * Dùng table layout và CSS inline để hiển thị ổn định trên Gmail/Outlook/mobile.
     */
    private static String wrapBrandedEmail(String subject, String content) {
        if (content != null && content.contains("data-gearzone-email")) {
            return content;
        }
        String safeSubject = escapeHtml(subject == null || subject.isBlank()
                ? "Thông báo từ GearZone" : subject.replace("[GearZone]", "").trim());
        String safeContent = content == null ? "" : content;

        String siteUrl = "https://gearzone.linhhq.io.vn";
        return "<!doctype html><html lang='vi'><head><meta charset='UTF-8'>"
                + "<meta name='viewport' content='width=device-width,initial-scale=1.0'>"
                + "<meta name='color-scheme' content='light'><title>" + safeSubject + "</title></head>"
                + "<body style='margin:0;padding:0;background:#f1f5f9;font-family:Inter,Arial,Helvetica,sans-serif;color:#334155;'>"
                + "<div style='display:none!important;max-height:0;overflow:hidden;opacity:0;color:transparent;'>"
                + safeSubject + " - Thông báo chính thức từ GearZone.</div>"
                + "<table role='presentation' width='100%' cellpadding='0' cellspacing='0' border='0' style='width:100%;background:#f1f5f9;padding:28px 12px;'>"
                + "<tr><td align='center'>"
                + "<table data-gearzone-email='true' role='presentation' width='100%' cellpadding='0' cellspacing='0' border='0' "
                + "style='width:100%;max-width:620px;background:#ffffff;border:1px solid #e2e8f0;border-radius:12px;overflow:hidden;'>"
                + "<tr><td align='center' style='padding:22px 24px 18px;background:#ffffff;border-bottom:3px solid #ff4757;'>"
                + "<table role='presentation' cellpadding='0' cellspacing='0' border='0'><tr>"
                + "<td valign='middle' style='padding-right:10px;'><img src='https://gearzone.linhhq.io.vn/views/components/image/GearZone.png' width='42' height='42' alt='GEARZONE' style='display:block;width:42px;height:42px;object-fit:contain;border:0;'></td>"
                + "<td valign='middle' align='left'><div style='font-family:Inter,Arial,sans-serif;font-size:25px;line-height:30px;font-weight:800;letter-spacing:1px;color:#0f172a;'>GEARZONE</div>"
                + "<div style='margin-top:3px;font-size:10px;line-height:14px;font-weight:700;letter-spacing:1.8px;color:#64748b;'>PC COMPONENTS &amp; GAMING</div></td>"
                + "</tr></table></td></tr>"
                + "<tr><td style='padding:28px 30px 30px;background:#ffffff;'>"
                + "<h1 style='margin:0 0 20px;font-family:Inter,Arial,sans-serif;font-size:20px;line-height:1.35;font-weight:700;color:#0f172a;'>"
                + safeSubject + "</h1>"
                + "<div style='font-family:Inter,Arial,Helvetica,sans-serif;font-size:14px;line-height:1.65;color:#475569;'>"
                + safeContent + "</div>"
                + "</td></tr>"
                + "<tr><td style='padding:22px 24px 18px;background:#f8fafc;border-top:1px solid #e2e8f0;'>"
                + "<div style='margin:0 0 6px;text-align:center;font-size:13px;line-height:1.5;font-weight:700;color:#0f172a;'>Công Ty TNHH GearZone — Chuyên linh kiện PC &amp; Phụ kiện Gaming</div>"
                + "<div style='text-align:center;font-size:11px;line-height:1.7;color:#64748b;'>"
                + "Địa chỉ: Số 13 Phan Tây Nhạc, Phường Xuân Phương, TP. Hà Nội<br>"
                + "Hotline: <a href='tel:0583463727' style='color:#e11d48;text-decoration:none;font-weight:700;'>0583 463 727</a>"
                + " &nbsp;|&nbsp; Email: <a href='mailto:admin@gearzone.linhhq.io.vn' style='color:#e11d48;text-decoration:none;'>admin@gearzone.linhhq.io.vn</a></div>"
                + "<div style='padding:14px 0 10px;text-align:center;font-size:11px;line-height:1.8;'>"
                + "<a href='" + siteUrl + "/home' style='color:#e11d48;text-decoration:none;font-weight:700;'>Trang chủ</a>"
                + " &nbsp;&nbsp;|&nbsp;&nbsp; <a href='" + siteUrl + "/promotion' style='color:#e11d48;text-decoration:none;font-weight:700;'>Khuyến mãi</a>"
                + " &nbsp;&nbsp;|&nbsp;&nbsp; <a href='" + siteUrl + "/warranty-lookup' style='color:#e11d48;text-decoration:none;font-weight:700;'>Tra cứu bảo hành</a>"
                + " &nbsp;&nbsp;|&nbsp;&nbsp; <a href='" + siteUrl + "/contact' style='color:#e11d48;text-decoration:none;font-weight:700;'>Hỗ trợ khách hàng</a></div>"
                + "<div style='padding-top:12px;border-top:1px solid #e2e8f0;text-align:center;font-size:10px;line-height:1.7;color:#94a3b8;'>"
                + "Email tự động từ hệ thống GearZone. Vui lòng không trả lời trực tiếp email này.<br>"
                + "&copy; 2026 GearZone. All rights reserved.</div>"
                + "</td></tr></table></td></tr></table></body></html>";
    }

    public static void guiMaOTP(String toEmail, String hoTen, String maXacThuc, int soPhutHieuLuc, String tieuDe, String loiNhan) {
        String subject = "[GearZone] " + tieuDe;
        String body = "<p style='margin:0 0 14px;'>Xin chào <strong style='color:#0f172a;'>"
                + escapeHtml(hoTen) + "</strong>,</p>"
                + "<p style='margin:0 0 18px;'>" + escapeHtml(loiNhan) + "</p>"
                + "<div style='margin:22px 0;padding:20px 14px;text-align:center;background:#fff1f2;"
                + "border:1px dashed #fb7185;border-radius:10px;'>"
                + "<div style='margin-bottom:8px;font-size:11px;line-height:16px;font-weight:700;"
                + "letter-spacing:1.5px;color:#be123c;'>MÃ XÁC THỰC CỦA BẠN</div>"
                + "<div style='font-size:34px;line-height:42px;font-weight:800;letter-spacing:8px;color:#e11d48;'>"
                + escapeHtml(maXacThuc) + "</div>"
                + "<div style='margin-top:8px;font-size:12px;color:#9f1239;'>Có hiệu lực trong "
                + soPhutHieuLuc + " phút</div></div>"
                + "<p style='margin:0 0 12px;'>Vui lòng nhập mã trên vào trang GearZone để tiếp tục.</p>"
                + "<div style='margin-top:20px;padding:13px 15px;background:#f8fafc;border-left:3px solid #ff4757;"
                + "border-radius:6px;font-size:12px;line-height:1.65;color:#64748b;'>"
                + "<strong style='color:#334155;'>Lưu ý bảo mật:</strong> Không chia sẻ mã này với bất kỳ ai. "
                + "GearZone không bao giờ yêu cầu bạn cung cấp OTP qua điện thoại hoặc tin nhắn. "
                + "Nếu bạn không thực hiện yêu cầu này, hãy bỏ qua email.</div>";
        sendAsync(toEmail, subject, body);
    }

    public static void warmUp() {
        if (GitHubConfig.isLocalQaEnabled()) return;
        if (!isConfigured()) {
            return;
        }
        if (!resendApiKey.isEmpty()) {
            System.out.println("[EMAIL] Sẵn sàng gửi qua Resend HTTP API (HTTPS 443).");
            return;
        }
        try {
            MAIL_EXECUTOR.submit(() -> {
                synchronized (TRANSPORT_LOCK) {
                    try {
                        long start = System.currentTimeMillis();
                        ensureConnected();
                        System.out.println("[EMAIL] Đã mở sẵn kết nối SMTP (Mất: " + (System.currentTimeMillis() - start) + " ms)");
                    } catch (Exception e) {
                        System.err.println("[EMAIL] Warm-up thất bại: " + e.getMessage());
                    }
                }
            });
        } catch (RejectedExecutionException ignored) {
        }
    }

    public static void shutdown() {
        MAIL_EXECUTOR.shutdown();
        try {
            if (!MAIL_EXECUTOR.awaitTermination(5, TimeUnit.SECONDS)) {
                MAIL_EXECUTOR.shutdownNow();
            }
        } catch (InterruptedException ignored) {
            MAIL_EXECUTOR.shutdownNow();
            Thread.currentThread().interrupt();
        }
        synchronized (TRANSPORT_LOCK) {
            closeTransportQuietly();
        }
    }

    private static String escapeHtml(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
