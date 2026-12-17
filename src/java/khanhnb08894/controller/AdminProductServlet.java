package khanhnb08894.controller;

import fourSome.model.Brands;
import fourSome.model.Categories;
import fourSome.model.Parts;
import fourSome.model.Users;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import fourSome.util.JsonTableAccess;
import fourSome.util.FormInput;
import fourSome.util.PaginationUtil;
import khanhnb08894.dao.*;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@MultipartConfig(fileSizeThreshold = 2 * 1024 * 1024, maxFileSize = 10L * 1024 * 1024, maxRequestSize = 12L * 1024 * 1024)
@WebServlet(name = "AdminProductServlet", urlPatterns = {"/admin/products", "/admin/product-form"})
public class AdminProductServlet extends HttpServlet {

    private PartsDAO partsDAO = new PartsDAO();
    private SpecCpuDAO cpuDAO = new SpecCpuDAO();
    private SpecMainboardDAO mbDAO = new SpecMainboardDAO();
    private SpecRamDAO ramDAO = new SpecRamDAO();
    private SpecVgaDAO vgaDAO = new SpecVgaDAO();
    private SpecStorageDAO storageDAO = new SpecStorageDAO();
    private SpecPsuDAO psuDAO = new SpecPsuDAO();
    private SpecCaseDAO caseDAO = new SpecCaseDAO();
    private SpecCoolerDAO coolerDAO = new SpecCoolerDAO();
    private khanhnb08894.dao.PartMediaDAO mediaDAO = new khanhnb08894.dao.PartMediaDAO();
    private SpecMonitorDAO monitorDAO = new SpecMonitorDAO();
    private SpecPeripheralDAO peripheralDAO = new SpecPeripheralDAO();

    private CategoriesDAO categoriesDAO = new CategoriesDAO();
    private BrandsDAO brandsDAO = new BrandsDAO();

    private String saveImage(HttpServletRequest request, int partId) throws IOException, ServletException {
        String url = null;
        Part filePart = request.getPart("imageFile");
        if (filePart == null || filePart.getSize() == 0) {
            filePart = request.getPart("productImage");
        }

        if (filePart != null && filePart.getSize() > 0) {
            String ct = filePart.getContentType() == null ? "" : filePart.getContentType().toLowerCase();
            if (!java.util.Arrays.asList("image/jpeg", "image/png", "image/webp", "image/gif").contains(ct)) {
                return "Ảnh phải là jpg, png, webp hoặc gif!";
            }
            if (filePart.getSize() > 2 * 1024 * 1024) {
                return "Ảnh tối đa 2MB!";
            }

            byte[] bytes = filePart.getInputStream().readAllBytes();
            url = fourSome.util.ImageStorageService.upload("product", bytes, ct);
        }

        if (url == null) {
            return null;
        }
        return mediaDAO.setPrimary(partId, url) ? null : "Không lưu được ảnh!";
    }

    private String saveVideo(HttpServletRequest request, int partId) throws IOException, ServletException {
        String videoUrl = request.getParameter("videoUrl");
        if (videoUrl == null || videoUrl.trim().isEmpty()) return null;
        String clean = videoUrl.trim();
        if (clean.length() > 2000) return "Đường dẫn video quá dài!";
        String lower = clean.toLowerCase(java.util.Locale.ROOT);
        boolean validScheme = lower.startsWith("https://") || lower.startsWith("http://")
                || lower.startsWith("/gearzone/");
        if (!validScheme) return "URL video phải bắt đầu bằng http://, https:// hoặc /gearzone/.";
        return mediaDAO.addVideo(partId, clean) ? null : "Không lưu được URL video giới thiệu!";
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        request.setAttribute("adminLayout", Boolean.TRUE);
        String action = request.getServletPath();

        request.setAttribute("categories", categoriesDAO.getAll());
        request.setAttribute("brands", brandsDAO.getAll());
        request.setAttribute("seriesList", new khanhnb08894.service.CatalogService().getAllSeries());
        request.setAttribute("sockets", new linhhqth08598.dao.SocketTypesDAO().getAll());

        if ("/admin/products".equals(action)) {
            // Nhận dữ liệu từ form tìm kiếm/lọc
            String keyword = request.getParameter("keyword");
            String catStr = request.getParameter("categoryId");
            String brandStr = request.getParameter("brandId");
            String seriesStr = request.getParameter("seriesId");

            Integer categoryId = parseNullableInt(catStr);
            Integer brandId = parseNullableInt(brandStr);
            Integer seriesId = parseNullableInt(seriesStr);

            List<Parts> partsList;

            // Nếu có nhập từ khóa hoặc chọn danh mục/thương hiệu thì gọi hàm Lọc
            if ((keyword != null && !keyword.trim().isEmpty()) || categoryId != null || brandId != null || seriesId != null) {
                partsList = partsDAO.filterAdminParts(categoryId, brandId, seriesId, keyword);
            } else {
                // Nếu không lọc thì lấy toàn bộ
                partsList = partsDAO.getAllWithImages();
            }

            // Phân trang 10 linh kiện / trang, giữ nguyên bộ lọc khi chuyển trang
            PaginationUtil pagination = new PaginationUtil(request.getParameter("page"), 20, partsList.size());
            List<Parts> pageList = new java.util.ArrayList<>(pagination.slice(partsList));
            StringBuilder pageUrl = new StringBuilder("/admin/products?_=1");
            if (keyword != null && !keyword.trim().isEmpty()) {
                pageUrl.append("&keyword=").append(java.net.URLEncoder.encode(keyword.trim(), java.nio.charset.StandardCharsets.UTF_8));
            }
            if (categoryId != null) pageUrl.append("&categoryId=").append(categoryId);
            if (brandId != null) pageUrl.append("&brandId=").append(brandId);
            if (seriesId != null) pageUrl.append("&seriesId=").append(seriesId);

            // Số lượng khả dụng được lấy từ inventory.json, không cho nhập/sửa thủ công tại bảng linh kiện.
            Map<Integer, Integer> availableStockByPart = new HashMap<>();
            Map<Integer, Integer> lowStockThresholdByPart = new HashMap<>();
            Map<Integer, Integer> serialAvailableByPart = new HashMap<>();
            try {
                for (JsonElement serialElement : JsonTableAccess.rows("part_serials")) {
                    if (serialElement == null || !serialElement.isJsonObject()) continue;
                    JsonObject serial = serialElement.getAsJsonObject();
                    if ("IN_STOCK".equalsIgnoreCase(serial.has("status") ? serial.get("status").getAsString() : "")
                            && serial.has("part_id") && !serial.get("part_id").isJsonNull()) {
                        serialAvailableByPart.merge(serial.get("part_id").getAsInt(), 1, Integer::sum);
                    }
                }
                for (JsonElement element : JsonTableAccess.rows("inventory")) {
                    if (element == null || !element.isJsonObject()) continue;
                    JsonObject inventory = element.getAsJsonObject();
                    if (!inventory.has("part_id") || inventory.get("part_id").isJsonNull()) continue;
                    int partId = inventory.get("part_id").getAsInt();
                    int stock = inventory.has("stock_quantity") && !inventory.get("stock_quantity").isJsonNull()
                            ? inventory.get("stock_quantity").getAsInt() : 0;
                    int reserved = inventory.has("reserved_quantity") && !inventory.get("reserved_quantity").isJsonNull()
                            ? inventory.get("reserved_quantity").getAsInt() : 0;
                    int threshold = inventory.has("low_stock_threshold") && !inventory.get("low_stock_threshold").isJsonNull()
                            ? inventory.get("low_stock_threshold").getAsInt() : 0;
                    int damaged = inventory.has("damaged_quantity") && !inventory.get("damaged_quantity").isJsonNull()
                            ? inventory.get("damaged_quantity").getAsInt() : 0;
                    int inventoryAvailable = Math.max(0, stock - reserved - damaged);
                    int serialAvailable = serialAvailableByPart.getOrDefault(partId, 0);
                    availableStockByPart.put(partId, Math.min(inventoryAvailable, serialAvailable));
                    lowStockThresholdByPart.put(partId, Math.max(0, threshold));
                }
            } catch (Exception ex) {
                // Không làm hỏng trang quản lý linh kiện nếu nguồn tồn kho tạm thời không truy cập được.
                System.err.println("[AdminProductServlet] Không đọc được inventory.json: " + ex.getMessage());
            }
            request.setAttribute("availableStockByPart", availableStockByPart);
            request.setAttribute("lowStockThresholdByPart", lowStockThresholdByPart);

            request.setAttribute("parts", pageList);
            request.setAttribute("pagination", pagination);
            request.setAttribute("paginationUrl", pageUrl.toString());
            request.setAttribute("partSpecsJson", buildPartSpecsJson(pageList));

            // Giữ lại giá trị trên form để hiển thị không bị mất sau khi ấn Lọc
            request.setAttribute("paramKeyword", keyword);
            request.setAttribute("paramCategoryId", categoryId);
            request.setAttribute("paramBrandId", brandId);
            request.setAttribute("paramSeriesId", seriesId);

            request.getRequestDispatcher("/views/khanhnb08894/admin/products.jsp").forward(request, response);

        } else if ("/admin/product-form".equals(action)) {
            // Gợi ý mã SKU theo danh mục (gọi bằng fetch từ form)
            if ("1".equals(request.getParameter("suggestCode"))) {
                response.setContentType("text/plain;charset=UTF-8");
                Integer catId = parseNullableInt(request.getParameter("categoryId"));
                Integer brandId = parseNullableInt(request.getParameter("brandId"));
                Integer seriesId = parseNullableInt(request.getParameter("seriesId"));
                response.getWriter().write(catId == null ? "" : partsDAO.suggestProductCode(codePrefixOf(catId, brandId, seriesId)));
                return;
            }
            request.setAttribute("seriesList", new khanhnb08894.service.CatalogService().getAllSeries());
            request.setAttribute("sockets", new linhhqth08598.dao.SocketTypesDAO().getAll());
            String editIdParam = request.getParameter("id");
            if (editIdParam != null && !editIdParam.trim().isEmpty()) {
                try {
                    int editId = Integer.parseInt(editIdParam.trim());
                    Parts editPart = partsDAO.findById(editId);
                    if (editPart != null) {
                        request.setAttribute("editPart", editPart);
                        List<String> existingVideos = mediaDAO.getVideosByPartId(editId);
                        request.setAttribute("editVideoUrl", existingVideos == null || existingVideos.isEmpty() ? "" : existingVideos.get(0));
                    }
                } catch (NumberFormatException ignored) {
                }
            }
            request.getRequestDispatcher("/views/khanhnb08894/admin/product_form.jsp").forward(request, response);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        String action = request.getParameter("action");
        HttpSession session = request.getSession();
        Users adminUser = (Users) session.getAttribute("loggedUser");

        try {
            // Thêm nhanh Socket CPU/Mainboard từ dropdown thông số kỹ thuật.
            if ("quickAddSocket".equals(action)) {
                quickAddSocket(request, response);
                return;
            }
            if ("quickAddSeries".equals(action)) {
                quickAddSeries(request, response);
                return;
            }

            // 0. THÊM NHANH THƯƠNG HIỆU / DANH MỤC (gọi bằng fetch từ nút "+" cạnh combobox)
            if ("quickAddBrand".equals(action) || "quickAddCategory".equals(action)) {
                quickAdd(request, response, "quickAddBrand".equals(action));
                return;
            }

            // 1. CHỨC NĂNG THÊM MỚI
            if ("save".equals(action) || "saveAndContinue".equals(action) || "saveProduct".equals(action)) {
                boolean fromForm = "1".equals(request.getParameter("fromForm"));
                try {
                    final int categoryId = FormInput.parseInt(request.getParameter("categoryId"), "danh mục", 1, Integer.MAX_VALUE);
                    final int brandId = FormInput.parseInt(request.getParameter("brandId"), "thương hiệu", 1, Integer.MAX_VALUE);
                    final Integer seriesId = resolveSeriesId(request, brandId);

                    final String partName = trimOrEmpty(request.getParameter("partName"));
                    if (partName.isEmpty()) {
                        throw new IllegalArgumentException("Vui lòng nhập tên linh kiện.");
                    }
                    if (partName.length() > 255) {
                        throw new IllegalArgumentException("Tên linh kiện tối đa 255 ký tự.");
                    }

                    // Mã SKU: để trống -> tự sinh theo danh mục; có nhập -> kiểm tra định dạng + trùng
                    String codeInput = trimOrEmpty(request.getParameter("productCode"));
                    if (codeInput.isEmpty()) {
                        codeInput = partsDAO.suggestProductCode(codePrefixOf(categoryId, brandId, seriesId));
                    } else {
                        if (codeInput.length() > 50) {
                            throw new IllegalArgumentException("Mã sản phẩm tối đa 50 ký tự.");
                        }
                        if (!codeInput.matches("[A-Za-z0-9._\\-]+")) {
                            throw new IllegalArgumentException("Mã sản phẩm chỉ gồm chữ, số và các ký tự . _ - (không dấu, không khoảng trắng).");
                        }
                        if (partsDAO.codeExists(codeInput, 0)) {
                            throw new IllegalArgumentException("Mã sản phẩm \"" + codeInput + "\" đã tồn tại. Hãy nhập mã khác hoặc để trống để hệ thống tự sinh.");
                        }
                    }
                    final String productCode = codeInput;

                    long basePrice = FormInput.parseMoney(request.getParameter("basePrice"), "giá niêm yết");
                    if (basePrice <= 0) {
                        throw new IllegalArgumentException("Giá niêm yết phải lớn hơn 0.");
                    }
                    Double salePrice = null; // Giá giảm chỉ do chương trình khuyến mãi quản lý.

                    int warrantyMonths = FormInput.parseInt(request.getParameter("warrantyMonths"), "thời gian bảo hành (tháng)", 0, 120);

                    String statusRaw = request.getParameter("status");
                    final String status = (statusRaw != null && statusRaw.matches("ACTIVE|HIDDEN|DISCONTINUED")) ? statusRaw : "ACTIVE";

                    // Mọi luồng tạo sản phẩm đều phải có đủ thông số kỹ thuật theo danh mục.
                    // Không cho phép modal/POST rút gọn tạo sản phẩm thiếu thông số.
                    validateSpecRequired(request, categoryId);

                    Parts part = new Parts();
                    part.setCategoryId(categoryId);
                    part.setBrandId(brandId);
                    part.setSeriesId(seriesId);
                    part.setProductCode(productCode);
                    part.setPartName(partName);
                    part.setBasePrice((double) basePrice);
                    part.setSalePrice(salePrice);
                    part.setWarrantyMonths(warrantyMonths);
                    part.setStatus(status);
                    if (categoryId == 1) part.setGamingPerformanceScore(FormInput.parseInt(request.getParameter("benchmarkScore"), "Điểm hiệu năng", 1, 100));
                    part.setDescription(request.getParameter("description"));

                    // Ghi parts.json + spec_* trong MỘT batch: lỗi ở bất kỳ bước nào thì không file nào bị ghi.
                    final Parts newPart = part;
                    final int[] newPartId = {0};
                    fourSome.util.GitHubJsonStore.runBatch("Create product " + productCode, () -> {
                        int id = partsDAO.insertAndReturnId(newPart);
                        if (id <= 0) throw new IllegalStateException("Không lưu được thông tin chung của linh kiện.");
                        if (!"ACTIVE".equals(status) && !partsDAO.setStatus(id, status))
                            throw new IllegalStateException("Không lưu được trạng thái linh kiện.");
                        syncSpecByCategory(request, id, categoryId, false);
                        newPartId[0] = id;
                    });
                    final int partId = newPartId[0];
                    // Ảnh / video: sản phẩm đã lưu xong, nếu lỗi chỉ cảnh báo
                    StringBuilder warn = new StringBuilder();
                    try {
                        String imageError = saveImage(request, partId);
                        if (imageError != null) warn.append(imageError);
                    } catch (Exception ex) {
                        warn.append("Không lưu được ảnh sản phẩm.");
                    }
                    try {
                        String videoError = saveVideo(request, partId);
                        if (videoError != null) {
                            if (warn.length() > 0) warn.append(' ');
                            warn.append(videoError);
                        }
                    } catch (Exception ex) {
                        if (warn.length() > 0) warn.append(' ');
                        warn.append("Không lưu được video giới thiệu.");
                    }
                    if (warn.length() > 0) {
                        session.setAttribute("error", "Đã lưu linh kiện nhưng: " + warn
                                + " Bạn có thể mở \"Sửa\" để tải lại ảnh/video.");
                    }
                    session.setAttribute("message", "Đã thêm linh kiện \"" + partName + "\" (mã " + productCode + ") thành công!");
                } catch (Exception e) {
                    if (!(e instanceof IllegalArgumentException)) {
                        e.printStackTrace();
                    }
                    String msg = userMessage(e);
                    if (fromForm) {
                        // Ở lại form, giữ nguyên dữ liệu đã nhập, hiện lỗi rõ ràng
                        loadFormLists(request);
                        request.setAttribute("error", msg);
                        request.setAttribute("formValues", paramsToJson(request));
                        request.getRequestDispatcher("/views/khanhnb08894/admin/product_form.jsp").forward(request, response);
                    } else {
                        session.setAttribute("error", msg);
                        response.sendRedirect(request.getContextPath() + "/admin/products");
                    }
                    return;
                }
                if ("saveAndContinue".equals(action)) {
                    response.sendRedirect(request.getContextPath() + "/admin/product-form");
                } else {
                    response.sendRedirect(request.getContextPath() + "/admin/products");
                }
                return;

            // 2. CHỨC NĂNG CẬP NHẬT (SỬA)
            } else if ("updateProduct".equals(action)) {
                try {
                    final int partId = FormInput.parseInt(request.getParameter("partId"), "mã linh kiện", 1, Integer.MAX_VALUE);
                    final int categoryId = FormInput.parseInt(request.getParameter("categoryId"), "danh mục", 1, Integer.MAX_VALUE);
                    final int brandId = FormInput.parseInt(request.getParameter("brandId"), "thương hiệu", 1, Integer.MAX_VALUE);
                    final Integer seriesId = resolveSeriesId(request, brandId);

                    final String productCode = trimOrEmpty(request.getParameter("productCode"));
                    final String partName = trimOrEmpty(request.getParameter("partName"));
                    if (partName.isEmpty()) {
                        throw new IllegalArgumentException("Vui lòng nhập tên linh kiện.");
                    }
                    if (productCode.isEmpty()) {
                        throw new IllegalArgumentException("Vui lòng nhập mã sản phẩm.");
                    }
                    if (productCode.length() > 50 || !productCode.matches("[A-Za-z0-9._\\-]+")) {
                        throw new IllegalArgumentException("Mã sản phẩm chỉ gồm chữ, số, . _ - và tối đa 50 ký tự.");
                    }
                    if (partsDAO.codeExists(productCode, partId)) {
                        throw new IllegalArgumentException("Mã sản phẩm \"" + productCode + "\" đã được linh kiện khác sử dụng.");
                    }

                    long basePrice = FormInput.parseMoney(request.getParameter("basePrice"), "giá niêm yết");
                    if (basePrice <= 0) {
                        throw new IllegalArgumentException("Giá niêm yết phải lớn hơn 0.");
                    }
                    Double salePrice = null; // Giá giảm chỉ do chương trình khuyến mãi quản lý.

                    int warrantyMonths = FormInput.parseInt(request.getParameter("warrantyMonths"), "thời gian bảo hành (tháng)", 0, 120);
                    String description = request.getParameter("description");
                    final String statusParam = request.getParameter("status");
                    validateSpecRequired(request, categoryId);

                    Parts part = new Parts();
                    part.setPartId(partId);
                    part.setCategoryId(categoryId);
                    part.setBrandId(brandId);
                    part.setSeriesId(seriesId);
                    part.setProductCode(productCode);
                    part.setPartName(partName);
                    part.setBasePrice((double) basePrice);
                    part.setSalePrice(salePrice);
                    part.setWarrantyMonths(warrantyMonths);
                    if (categoryId == 1) part.setGamingPerformanceScore(FormInput.parseInt(request.getParameter("benchmarkScore"), "Điểm hiệu năng", 1, 100));
                    part.setDescription(description);

                    // Cập nhật parts.json + spec_* trong MỘT batch: lỗi thì không file nào bị ghi (không cần hoàn tác thủ công).
                    final Parts updatedPart = part;
                    fourSome.util.GitHubJsonStore.runBatch("Update product " + productCode, () -> {
                        if (!partsDAO.update(updatedPart)) throw new IllegalStateException("Không cập nhật được thông tin chung của linh kiện.");
                        if (statusParam != null && statusParam.matches("ACTIVE|HIDDEN|DISCONTINUED") && !partsDAO.setStatus(partId, statusParam))
                            throw new IllegalStateException("Không cập nhật được trạng thái linh kiện.");
                        syncSpecByCategory(request, partId, categoryId, true);
                    });

                    StringBuilder warn = new StringBuilder();
                    try {
                        String imageError = saveImage(request, partId);
                        if (imageError != null) warn.append(imageError);
                    } catch (Exception ex) {
                        warn.append("Không lưu được ảnh sản phẩm.");
                    }
                    try {
                        String videoError = saveVideo(request, partId);
                        if (videoError != null) {
                            if (warn.length() > 0) warn.append(' ');
                            warn.append(videoError);
                        }
                    } catch (Exception ex) {
                        if (warn.length() > 0) warn.append(' ');
                        warn.append("Không lưu được video giới thiệu.");
                    }
                    if (adminUser != null) {
                        new linhhqth08598.service.AuditLogService().logAction(
                                adminUser.getUserId(), "UPDATE_PRODUCT", "parts", partId,
                                "Cập nhật linh kiện: " + partName + " (" + productCode + ")");
                    }
                    if (warn.length() > 0) {
                        session.setAttribute("error", "Đã cập nhật linh kiện nhưng: " + warn);
                    } else {
                        session.setAttribute("message", "Cập nhật linh kiện thành công!");
                    }
                } catch (Exception updateError) {
                    if (!(updateError instanceof IllegalArgumentException)) {
                        updateError.printStackTrace();
                    }
                    session.setAttribute("error", "Cập nhật thất bại, dữ liệu cũ được giữ nguyên. " + userMessage(updateError));
                }
                response.sendRedirect(request.getContextPath() + "/admin/products");
                return;

            // 3. CHỨC NĂNG ẨN (SOFT DELETE)
            } else if ("deleteProduct".equals(action)) {
                int id = Integer.parseInt(request.getParameter("partId"));
                if (partsDAO.softDelete(id)) {
                    session.setAttribute("message", "Đã ẩn linh kiện thành công!");
                } else {
                    session.setAttribute("error", "Không thể ẩn linh kiện này.");
                }
                response.sendRedirect(request.getContextPath() + "/admin/products");
                return;

            // 4. CHỨC NĂNG HIỆN LẠI (RESTORE)
            } else if ("restoreProduct".equals(action)) {
                int id = Integer.parseInt(request.getParameter("partId"));
                if (partsDAO.setStatus(id, "ACTIVE")) {
                    session.setAttribute("message", "Đã hiển thị lại linh kiện!");
                } else {
                    session.setAttribute("error", "Không thể thay đổi trạng thái.");
                }
                response.sendRedirect(request.getContextPath() + "/admin/products");
                return;

            // 5. CHỨC NĂNG XÓA VĨNH VIỄN (HARD DELETE)
            } else if ("hardDeleteProduct".equals(action)) {
                String idParam = request.getParameter("partId");
                if (idParam != null && !idParam.trim().isEmpty()) {
                    int id = Integer.parseInt(idParam);
                    if (partsDAO.delete(id)) {
                        session.setAttribute("message", "Đã xóa vĩnh viễn linh kiện thành công!");
                    } else {
                        session.setAttribute("error", "Không thể xóa vĩnh viễn (đang có dữ liệu liên quan ở đơn hàng/giỏ hàng).");
                    }
                }
                response.sendRedirect(request.getContextPath() + "/admin/products");
                return;
            }

        } catch (Exception e) {
            e.printStackTrace();
            session = request.getSession();
            session.setAttribute("error", "Lỗi xử lý linh kiện: " + e.getMessage());
            response.sendRedirect(request.getContextPath() + "/admin/products");
            return;
        }
        response.sendRedirect(request.getContextPath() + "/admin/products");
    }

    private String categoryCodeFor(int categoryId) {
        for (Categories category : categoriesDAO.getAll()) {
            if (category != null && category.getCategoryId() != null && category.getCategoryId() == categoryId)
                return trimOrEmpty(category.getCategoryCode()).toUpperCase(java.util.Locale.ROOT);
        }
        return "";
    }

    private void syncSpecByCategory(HttpServletRequest request, int partId, int categoryId, boolean isUpdate) {
        try {
            String categoryCode = categoryCodeFor(categoryId);
            if (categoryId == 1) {
                String socketStr = request.getParameter("socketId");
                String coresStr = request.getParameter("cores");
                if (socketStr != null && !socketStr.trim().isEmpty() && coresStr != null && !coresStr.trim().isEmpty()) {
                    int socketId = Integer.parseInt(socketStr.trim());
                    int cores = parseIntegerParameter(coresStr, "Số nhân", 1, 128);
                    int threads = parseIntegerParameter(request.getParameter("threads"), "Số luồng", 1, 256);
                    double baseClock = Double.parseDouble(request.getParameter("baseClock").trim());
                    double boostClock = Double.parseDouble(request.getParameter("boostClock").trim());
                    int tdp = parseIntegerParameter(request.getParameter("tdp"), "TDP", 1, 1000);
                    String supportedRamType = request.getParameter("supportedRamType");
                    if (isUpdate) {
                        if (!cpuDAO.update(partId, socketId, cores, threads, baseClock, boostClock, tdp, supportedRamType)) {
                            requireSpecWrite(cpuDAO.insert(partId, socketId, cores, threads, baseClock, boostClock, tdp, supportedRamType), "CPU", partId);
                        }
                    } else {
                        requireSpecWrite(cpuDAO.insert(partId, socketId, cores, threads, baseClock, boostClock, tdp, supportedRamType), "CPU", partId);
                    }
                }
            } else if (categoryId == 2) {
                String socketStr = request.getParameter("socketId");
                String chipset = request.getParameter("chipset");
                if (socketStr != null && !socketStr.trim().isEmpty() && chipset != null && !chipset.trim().isEmpty()) {
                    int socketId = Integer.parseInt(socketStr.trim());
                    String formFactor = request.getParameter("formFactor");
                    String ramStd = request.getParameter("ramStandard");
                    int ramSlots = parseOrDefault(request.getParameter("ramSlots"), 4);
                    int maxRamSpeed = parseOrDefault(request.getParameter("maxRamSpeedMhz"), 3200);
                    int maxRamCap = parseOrDefault(request.getParameter("maxRamCapacityGb"), 64);
                    int m2Slots = parseOrDefault(request.getParameter("m2SlotsCount"), 2);
                    boolean supportsNvme = parseBoolOrDefault(request.getParameter("supportsNvme"), false);
                    String pcieGen = request.getParameter("pcieGeneration");
                    int sataPorts = parseOrDefault(request.getParameter("sataPortsCount"), 4);
                    String cpuPowerConn = request.getParameter("cpuPowerConnectors");
                    String supCpuGens = request.getParameter("supportedCpuGenerations");
                    if (isUpdate) {
                        if (!mbDAO.updateFull(partId, socketId, chipset.trim(), formFactor, ramStd, ramSlots,
                                maxRamSpeed, maxRamCap, m2Slots, supportsNvme, pcieGen, sataPorts, cpuPowerConn, supCpuGens)) {
                            requireSpecWrite(mbDAO.insertFull(partId, socketId, chipset.trim(), formFactor, ramStd, ramSlots,
                                    maxRamSpeed, maxRamCap, m2Slots, supportsNvme, pcieGen, sataPorts, cpuPowerConn, supCpuGens), "Mainboard", partId);
                        }
                    } else {
                        requireSpecWrite(mbDAO.insertFull(partId, socketId, chipset.trim(), formFactor, ramStd, ramSlots,
                                maxRamSpeed, maxRamCap, m2Slots, supportsNvme, pcieGen, sataPorts, cpuPowerConn, supCpuGens), "Mainboard", partId);
                    }
                }
            } else if (categoryId == 3) {
                String ddrType = request.getParameter("ddrType");
                String capStr = request.getParameter("capacityGb");
                if (ddrType != null && !ddrType.trim().isEmpty() && capStr != null && !capStr.trim().isEmpty()) {
                    int cap = Integer.parseInt(capStr.trim());
                    int bus = parseOrDefault(request.getParameter("busSpeedMhz"), 3200);
                    int modCount = parseOrDefault(request.getParameter("moduleCount"), 1);
                    String cas = request.getParameter("casLatency");
                    if (isUpdate) {
                        if (!ramDAO.update(partId, ddrType.trim(), cap, bus, modCount, cas)) {
                            requireSpecWrite(ramDAO.insert(partId, ddrType.trim(), cap, bus, modCount, cas), "RAM", partId);
                        }
                    } else {
                        requireSpecWrite(ramDAO.insert(partId, ddrType.trim(), cap, bus, modCount, cas), "RAM", partId);
                    }
                }
            } else if (categoryId == 4) {
                String gpuChipset = trimOrEmpty(request.getParameter("gpuChipset"));
                int vram = FormInput.parseInt(request.getParameter("vramCapacityGb"), "Dung lượng VRAM", 1, 256);
                String vramType = trimOrEmpty(request.getParameter("vramType"));
                int recPsu = FormInput.parseInt(request.getParameter("recommendedPsuWatts"), "Nguồn đề xuất", 1, 3000);
                int tgp = FormInput.parseInt(request.getParameter("tgpWatts"), "TGP", 1, 3000);
                int lengthMm = FormInput.parseInt(request.getParameter("lengthMm"), "Chiều dài card", 1, 1000);
                String powerConn = trimOrEmpty(request.getParameter("powerConnectors"));
                String pcieIf = trimOrEmpty(request.getParameter("pcieInterface"));
                int hdmi = FormInput.parseInt(request.getParameter("hdmiPorts"), "Số cổng HDMI", 0, 10);
                int dp = FormInput.parseInt(request.getParameter("displayportPorts"), "Số cổng DisplayPort", 0, 10);
                String hdmiVersion = trimOrEmpty(request.getParameter("hdmiVersion"));
                String displayportVersion = trimOrEmpty(request.getParameter("displayportVersion"));
                if (gpuChipset.isEmpty() || vramType.isEmpty() || powerConn.isEmpty() || pcieIf.isEmpty()) {
                    throw new IllegalArgumentException("Vui lòng nhập đầy đủ thông số VGA/GPU.");
                }
                if ((hdmi > 0 && hdmiVersion.isEmpty()) || (dp > 0 && displayportVersion.isEmpty()))
                    throw new IllegalArgumentException("Vui lòng nhập phiên bản cho từng cổng xuất hình VGA đang có.");
                if (isUpdate) {
                    if (!vgaDAO.updateFull(partId, gpuChipset, vram, vramType, recPsu, tgp, powerConn, lengthMm, pcieIf, hdmi, dp, hdmiVersion, displayportVersion)) {
                        requireSpecWrite(vgaDAO.insertFull(partId, gpuChipset, vram, vramType, recPsu, tgp, powerConn, lengthMm, pcieIf, hdmi, dp, hdmiVersion, displayportVersion), "VGA", partId);
                    }
                } else {
                    requireSpecWrite(vgaDAO.insertFull(partId, gpuChipset, vram, vramType, recPsu, tgp, powerConn, lengthMm, pcieIf, hdmi, dp, hdmiVersion, displayportVersion), "VGA", partId);
                }
            } else if (categoryId == 5 || categoryId == 6) {
                String storageType = request.getParameter("storageType");
                if (storageType == null || storageType.trim().isEmpty()) storageType = categoryId == 6 ? "HDD" : "SSD";
                String capStr = request.getParameter("capacityGb");
                if (storageType != null && !storageType.trim().isEmpty() && capStr != null && !capStr.trim().isEmpty()) {
                    int cap = Integer.parseInt(capStr.trim());
                    String formFactor = request.getParameter("formFactor");
                    String iface = request.getParameter("interface");
                    Integer readSp = parseNullableInt(request.getParameter("readSpeedMbps"));
                    Integer writeSp = parseNullableInt(request.getParameter("writeSpeedMbps"));
                    if (isUpdate) {
                        if (!storageDAO.update(partId, storageType.trim(), formFactor, iface, cap, readSp, writeSp)) {
                            requireSpecWrite(storageDAO.insert(partId, storageType.trim(), formFactor, iface, cap, readSp, writeSp), "SSD/HDD", partId);
                        }
                    } else {
                        requireSpecWrite(storageDAO.insert(partId, storageType.trim(), formFactor, iface, cap, readSp, writeSp), "SSD/HDD", partId);
                    }
                }
            } else if (categoryId == 7) {
                String wattStr = request.getParameter("wattage");
                if (wattStr != null && !wattStr.trim().isEmpty()) {
                    int watt = Integer.parseInt(wattStr.trim());
                    String eff = request.getParameter("efficiencyRating");
                    String modType = request.getParameter("modularType");
                    int pcieCnt = parseOrDefault(request.getParameter("pcieConnectorsCount"), 2);
                    boolean has12v = "1".equals(request.getParameter("has12vhpwr")) || "true".equalsIgnoreCase(request.getParameter("has12vhpwr"));
                    int epsCnt = parseOrDefault(request.getParameter("epsConnectorsCount"), 1);
                    String ff = request.getParameter("formFactor");
                    if (isUpdate) {
                        if (!psuDAO.update(partId, watt, eff, modType, pcieCnt, has12v, epsCnt, ff)) {
                            requireSpecWrite(psuDAO.insert(partId, watt, eff, modType, pcieCnt, has12v, epsCnt, ff), "PSU", partId);
                        }
                    } else {
                        requireSpecWrite(psuDAO.insert(partId, watt, eff, modType, pcieCnt, has12v, epsCnt, ff), "PSU", partId);
                    }
                }
            } else if (categoryId == 8) {
                String caseFormFactor = request.getParameter("caseFormFactor");
                if (caseFormFactor != null && !caseFormFactor.trim().isEmpty()) {
                    int maxVga = parseOrDefault(request.getParameter("maxVgaLengthMm"), 320);
                    int maxCooler = parseOrDefault(request.getParameter("maxCpuCoolerHeightMm"), 160);
                    String fanInfo = request.getParameter("fanSupportInfo");
                    if (isUpdate) {
                        if (!caseDAO.update(partId, caseFormFactor.trim(), maxVga, maxCooler, fanInfo)) {
                            requireSpecWrite(caseDAO.insert(partId, caseFormFactor.trim(), maxVga, maxCooler, fanInfo), "Case", partId);
                        }
                    } else {
                        requireSpecWrite(caseDAO.insert(partId, caseFormFactor.trim(), maxVga, maxCooler, fanInfo), "Case", partId);
                    }
                }
            } else if ("COOLER".equals(categoryCode)) {
                String coolerType = request.getParameter("coolerType");
                if (coolerType != null && !coolerType.trim().isEmpty()) {
                    int maxTdp = parseOrDefault(request.getParameter("maxTdp"), 180);
                    int heightMm = parseOrDefault(request.getParameter("heightMm"), 155);
                    Integer radSize = parseNullableInt(request.getParameter("radiatorSizeMm"));
                    String sockets = request.getParameter("supportedSockets");
                    if (isUpdate) {
                        if (!coolerDAO.update(partId, coolerType.trim(), heightMm, radSize, sockets, maxTdp)) {
                            requireSpecWrite(coolerDAO.insert(partId, coolerType.trim(), heightMm, radSize, sockets, maxTdp), "Cooler", partId);
                        }
                    } else {
                        requireSpecWrite(coolerDAO.insert(partId, coolerType.trim(), heightMm, radSize, sockets, maxTdp), "Cooler", partId);
                    }
                }
            } else if (categoryId == 10) {
                String screenSize = request.getParameter("screenSize");
                if (screenSize != null && !screenSize.trim().isEmpty()) {
                    String res = request.getParameter("resolution");
                    int hz = parseOrDefault(request.getParameter("refreshRate"), 60);
                    String panel = request.getParameter("panelType");
                    Double respMs = parseNullableDouble(request.getParameter("responseTimeMs"));
                    String sync = request.getParameter("adaptiveSync");
                    int hdmi = parseOrDefault(request.getParameter("hdmiPorts"), 1);
                    int dp = parseOrDefault(request.getParameter("displayportPorts"), 1);
                    String hdmiVer = request.getParameter("hdmiVersion");
                    String dpVer = request.getParameter("displayportVersion");
                    if ((hdmi > 0 && trimOrEmpty(hdmiVer).isEmpty()) || (dp > 0 && trimOrEmpty(dpVer).isEmpty()))
                        throw new IllegalArgumentException("Vui lòng nhập phiên bản HDMI/DisplayPort của màn hình.");
                    if (isUpdate) {
                        if (!monitorDAO.updateFull(partId, screenSize.trim(), res, hz, panel, respMs, sync, hdmi, dp, hdmiVer, dpVer)) {
                            requireSpecWrite(monitorDAO.insertFull(partId, screenSize.trim(), res, hz, panel, respMs, sync, hdmi, dp, hdmiVer, dpVer), "Monitor", partId);
                        }
                    } else {
                        requireSpecWrite(monitorDAO.insertFull(partId, screenSize.trim(), res, hz, panel, respMs, sync, hdmi, dp, hdmiVer, dpVer), "Monitor", partId);
                    }
                }
            } else if (categoryId == 11) {
                String gearType = request.getParameter("gearType");
                if (gearType != null && !gearType.trim().isEmpty()) {
                    String conn = request.getParameter("connectivity");
                    String swOrDpi = request.getParameter("switchOrDpi");
                    String layout = request.getParameter("layout");
                    Integer dpiMax = parseNullableInt(request.getParameter("dpiMax"));
                    Integer pollingHz = parseNullableInt(request.getParameter("pollingRateHz"));
                    Integer weightG = parseNullableInt(request.getParameter("weightG"));
                    if (isUpdate) {
                        if (!peripheralDAO.updateFull(partId, gearType.trim(), conn, swOrDpi, layout, dpiMax, pollingHz, weightG)) {
                            requireSpecWrite(peripheralDAO.insertFull(partId, gearType.trim(), conn, swOrDpi, layout, dpiMax, pollingHz, weightG), "Peripheral", partId);
                        }
                    } else {
                        requireSpecWrite(peripheralDAO.insertFull(partId, gearType.trim(), conn, swOrDpi, layout, dpiMax, pollingHz, weightG), "Peripheral", partId);
                    }
                }
            }
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Thông số kỹ thuật phải là số hợp lệ (kiểm tra Socket ID, số nhân, dung lượng, công suất...).", e);
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("Không lưu được thông số kỹ thuật: " + userMessage(e), e);
        }
    }

    // ===================== HÀM HỖ TRỢ =====================

    private static String trimOrEmpty(String s) {
        return s == null ? "" : s.trim();
    }

    /** Thông báo lỗi thân thiện: ưu tiên lỗi SQL gốc (trùng mã, khóa ngoại...) nếu có. */
    private static String userMessage(Throwable e) {
        if (e instanceof IllegalArgumentException) {
            return FormInput.friendlyError(e);
        }
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof java.sql.SQLException) {
                return FormInput.friendlyError(t);
            }
            if (t.getCause() == t) break;
        }
        return FormInput.friendlyError(e);
    }

    /** SKU theo danh mục-thương hiệu-dòng sản phẩm, ví dụ CPU-INTEL-CORE-ULTRA-0001. */
    private String codePrefixOf(int categoryId, Integer brandId, Integer seriesId) {
        String category = "SP";
        for (Categories c : categoriesDAO.getAll()) {
            if (c.getCategoryId() == categoryId) {
                String token = skuToken(c.getCategoryCode());
                if (!token.isEmpty()) category = token;
                break;
            }
        }
        StringBuilder prefix = new StringBuilder(category);
        if (brandId != null && brandId > 0) {
            for (Brands b : brandsDAO.getAll()) {
                if (b.getBrandId() == brandId) {
                    String token = skuToken(b.getBrandName());
                    if (!token.isEmpty()) prefix.append("-").append(token);
                    break;
                }
            }
        }
        if (seriesId != null && seriesId > 0) {
            for (fourSome.model.ProductSeries series : new ProductSeriesDAO().getAll()) {
                if (series.getSeriesId() != null && series.getSeriesId().equals(seriesId)) {
                    String token = skuToken(series.getSeriesName());
                    if (!token.isEmpty()) prefix.append("-").append(token);
                    break;
                }
            }
        }
        String result = prefix.toString();
        return result.length() > 42 ? result.substring(0, 42).replaceAll("-+$", "") : result;
    }

    private static String skuToken(String value) {
        if (value == null) return "";
        return value.trim().toUpperCase(java.util.Locale.ROOT)
                .replaceAll("[^A-Z0-9]+", "-").replaceAll("^-+|-+$", "");
    }

    private void loadFormLists(HttpServletRequest request) {
        request.setAttribute("adminLayout", Boolean.TRUE);
        request.setAttribute("categories", categoriesDAO.getAll());
        request.setAttribute("brands", brandsDAO.getAll());
        request.setAttribute("seriesList", new khanhnb08894.service.CatalogService().getAllSeries());
    }

    /** Gom toàn bộ giá trị form thành JSON để điền lại form khi có lỗi (không mất dữ liệu đã nhập). */
    private String paramsToJson(HttpServletRequest request) {
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (java.util.Map.Entry<String, String[]> en : request.getParameterMap().entrySet()) {
            String k = en.getKey();
            if ("action".equals(k) || "fromForm".equals(k) || en.getValue() == null || en.getValue().length == 0) continue;
            if (!first) sb.append(',');
            first = false;
            sb.append('"').append(escapeJson(k).replace("<", "\\u003c")).append("\":\"")
              .append(escapeJson(en.getValue()[0]).replace("<", "\\u003c")).append('"');
        }
        return sb.append('}').toString();
    }

    /** Thông số bắt buộc theo danh mục (ID 1..11). Thiếu -> báo rõ thiếu mục nào, không tạo sản phẩm. */
    private void validateSpecRequired(HttpServletRequest request, int categoryId) {
        String categoryCode = categoryCodeFor(categoryId);
        String[][] req;
        switch (categoryId) {
            case 1: req = new String[][]{{"socketId", "Socket CPU"}, {"cores", "Số nhân"}, {"threads", "Số luồng"}, {"baseClock", "Xung cơ bản"}, {"boostClock", "Xung tối đa"}, {"tdp", "TDP"}, {"supportedRamType", "Chuẩn RAM CPU hỗ trợ"}, {"benchmarkScore", "Điểm hiệu năng"}}; break;
            case 2: req = new String[][]{{"socketId","Socket Mainboard"},{"chipset","Chipset"},{"formFactor","Form Factor"},{"ramStandard","Chuẩn RAM"},{"ramSlots","Số khe RAM"},{"maxRamSpeedMhz","RAM tối đa (MHz)"},{"maxRamCapacityGb","RAM tối đa (GB)"},{"m2SlotsCount","Số khe M.2"},{"supportsNvme","Hỗ trợ NVMe"},{"pcieGeneration","PCIe generation"},{"sataPortsCount","Số cổng SATA"},{"supportedCpuGenerations","Thế hệ CPU hỗ trợ"}}; break;
            case 3: req = new String[][]{{"ddrType","Chuẩn RAM"},{"capacityGb","Dung lượng RAM"},{"busSpeedMhz","Tốc độ Bus RAM"},{"moduleCount","Số thanh RAM"}}; break;
            case 4: req = new String[][]{
                {"gpuChipset", "GPU Chipset"}, {"vramCapacityGb", "Dung lượng VRAM"},
                {"vramType", "Loại VRAM"}, {"recommendedPsuWatts", "Nguồn đề xuất"},
                {"tgpWatts", "TGP"}, {"lengthMm", "Chiều dài card"},
                {"powerConnectors", "Đầu cấp nguồn"}, {"pcieInterface", "Giao tiếp PCIe"},
                {"hdmiPorts", "Số cổng HDMI"}, {"displayportPorts", "Số cổng DisplayPort"},
                {"hdmiVersion", "Phiên bản HDMI VGA"}, {"displayportVersion", "Phiên bản DisplayPort VGA"}
            }; break;
            case 5: case 6: req = new String[][]{{"storageType","Loại ổ cứng"},{"formFactor","Form Factor ổ cứng"},{"interface","Chuẩn giao tiếp ổ cứng"},{"capacityGb","Dung lượng ổ cứng"}}; break;
            case 7: req = new String[][]{{"wattage","Công suất nguồn"},{"efficiencyRating","Chứng nhận hiệu suất"}}; break;
            case 8: req = new String[][]{{"caseFormFactor", "Mainboard hỗ trợ"}, {"maxVgaLengthMm", "Chiều dài VGA tối đa"}, {"maxCpuCoolerHeightMm", "Chiều cao tản tối đa"}}; break;
            case 9: req = "COOLER".equals(categoryCode) ? new String[][]{{"coolerType", "Loai tan"}, {"heightMm", "Chieu cao tan"}, {"supportedSockets", "Socket ho tro"}} : new String[0][0]; break;
            case 10: req = new String[][]{{"screenSize", "Kích thước màn hình"}, {"hdmiPorts", "Số cổng HDMI"}, {"displayportPorts", "Số cổng DisplayPort"}, {"hdmiVersion", "Phiên bản HDMI màn hình"}, {"displayportVersion", "Phiên bản DisplayPort màn hình"}}; break;
            case 11: req = new String[][]{{"gearType", "Loại thiết bị"}}; break;
            default: return;
        }
        java.util.List<String> missing = new java.util.ArrayList<>();
        for (String[] r : req) {
            if ("supportsNvme".equals(r[0])) continue; // Checkbox unchecked is valid "Không".
            if (trimOrEmpty(request.getParameter(r[0])).isEmpty()) missing.add(r[1]);
        }
        if (!missing.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập thông số kỹ thuật bắt buộc: " + String.join(", ", missing) + ".");
        }
        if (categoryId == 1) {
            String ram = trimOrEmpty(request.getParameter("supportedRamType"));
            if (!"DDR4".equalsIgnoreCase(ram) && !"DDR5".equalsIgnoreCase(ram)) throw new IllegalArgumentException("Chuẩn RAM CPU chỉ được chọn DDR4 hoặc DDR5.");
            int score = FormInput.parseInt(request.getParameter("benchmarkScore"), "Điểm hiệu năng", 1, 100);
            double base = Double.parseDouble(request.getParameter("baseClock").trim());
            double boost = Double.parseDouble(request.getParameter("boostClock").trim());
            if (base <= 0 || boost < base) throw new IllegalArgumentException("Xung tối đa phải lớn hơn hoặc bằng xung cơ bản và cả hai phải lớn hơn 0.");
        } else if (categoryId == 2) {
            String ff = trimOrEmpty(request.getParameter("formFactor")).toUpperCase(java.util.Locale.ROOT);
            if (!java.util.Set.of("ATX", "M-ATX", "ITX", "E-ATX").contains(ff)) throw new IllegalArgumentException("Form Factor Mainboard không hợp lệ.");
            String ram = trimOrEmpty(request.getParameter("ramStandard"));
            if (!"DDR4".equalsIgnoreCase(ram) && !"DDR5".equalsIgnoreCase(ram)) throw new IllegalArgumentException("Chuẩn RAM Mainboard chỉ được chọn DDR4 hoặc DDR5.");
            FormInput.parseInt(request.getParameter("ramSlots"), "Số khe RAM", 1, 16);
        FormInput.parseInt(request.getParameter("maxRamSpeedMhz"), "RAM tối đa", 1, 20000);
            FormInput.parseInt(request.getParameter("maxRamCapacityGb"), "Dung lượng RAM tối đa", 1, 2048);
            FormInput.parseInt(request.getParameter("m2SlotsCount"), "Số khe M.2", 0, 20);
            FormInput.parseInt(request.getParameter("sataPortsCount"), "Số cổng SATA", 0, 30);
            String nvmeValue=trimOrEmpty(request.getParameter("supportsNvme"));
            if(!nvmeValue.isEmpty()&&!java.util.Set.of("true","false","1","0","on","yes").contains(nvmeValue.toLowerCase(java.util.Locale.ROOT)))
                throw new IllegalArgumentException("Giá trị Hỗ trợ NVMe không hợp lệ.");
}
        else if (categoryId == 3) {
            FormInput.parseInt(request.getParameter("capacityGb"), "Dung lượng RAM", 1, 2048);
            FormInput.parseInt(request.getParameter("busSpeedMhz"), "Tốc độ Bus RAM", 1, 20000);
            FormInput.parseInt(request.getParameter("moduleCount"), "Số thanh RAM", 1, 16);
        } else if (categoryId == 5 || categoryId == 6) {
            String expected = categoryId == 6 ? "HDD" : "SSD";
            if (!expected.equalsIgnoreCase(trimOrEmpty(request.getParameter("storageType"))))
                throw new IllegalArgumentException("Loại ổ cứng phải khớp danh mục " + expected + ".");
            if (trimOrEmpty(request.getParameter("interface")).isEmpty() || trimOrEmpty(request.getParameter("formFactor")).isEmpty())
                throw new IllegalArgumentException("Vui lòng nhập chuẩn giao tiếp và Form Factor ổ cứng.");
        } else if (categoryId == 7) {
            FormInput.parseInt(request.getParameter("wattage"), "Công suất nguồn", 50, 3000);
        } else if ("COOLER".equals(categoryCode)) {
            String coolerType = trimOrEmpty(request.getParameter("coolerType"));
            if (!"AIR".equalsIgnoreCase(coolerType) && !"AIO_LIQUID".equalsIgnoreCase(coolerType))
                throw new IllegalArgumentException("Loại tản nhiệt chỉ được là AIR hoặc AIO_LIQUID.");
            if ("AIR".equalsIgnoreCase(coolerType))
                FormInput.parseInt(request.getParameter("heightMm"), "Chiều cao tản nhiệt", 1, 500);
        }
    }

    /** Thêm nhanh dòng sản phẩm theo thương hiệu ngay tại form linh kiện. */
    private void quickAddSeries(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setContentType("application/json;charset=UTF-8");
        try {
            int brandId = FormInput.parseInt(request.getParameter("brandId"), "thương hiệu", 1, Integer.MAX_VALUE);
            String name = trimOrEmpty(request.getParameter("name"));
            if (name.isEmpty() || name.length() > 100) throw new IllegalArgumentException("Tên dòng sản phẩm phải có từ 1 đến 100 ký tự.");
            khanhnb08894.dao.ProductSeriesDAO dao = new khanhnb08894.dao.ProductSeriesDAO();
            if (dao.exists(brandId, name)) throw new IllegalArgumentException("Dòng sản phẩm này đã tồn tại trong thương hiệu đã chọn.");
            if (!dao.insert(brandId, name)) throw new IllegalStateException("Không thể thêm dòng sản phẩm.");
            fourSome.model.ProductSeries saved = dao.getAll().stream()
                    .filter(x -> x.getBrandId() != null && x.getBrandId() == brandId
                            && x.getSeriesName() != null && x.getSeriesName().equalsIgnoreCase(name)
                            && "ACTIVE".equalsIgnoreCase(x.getStatus()))
                    .findFirst().orElse(null);
            if (saved == null || saved.getSeriesId() == null) throw new IllegalStateException("Đã lưu nhưng không đọc lại được dòng sản phẩm.");
            response.getWriter().write(new com.google.gson.Gson().toJson(java.util.Map.of(
                    "ok", true, "id", saved.getSeriesId(), "name", saved.getSeriesName(), "brandId", brandId)));
        } catch (Exception e) {
            response.getWriter().write(new com.google.gson.Gson().toJson(java.util.Map.of(
                    "ok", false, "message", e.getMessage() == null ? "Không thêm được dòng sản phẩm." : e.getMessage())));
        }
    }

    /** Thêm nhanh Socket từ dropdown thông số, trả về ID thật và tên vừa lưu. */
    private void quickAddSocket(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setContentType("application/json;charset=UTF-8");
        try {
            String name = trimOrEmpty(request.getParameter("name"));
            if (name.isEmpty() || name.length() > 100)
                throw new IllegalArgumentException("Tên Socket phải có từ 1 đến 100 ký tự.");
            linhhqth08598.dao.SocketTypesDAO dao = new linhhqth08598.dao.SocketTypesDAO();
            if (dao.checkNameExist(name, 0))
                throw new IllegalArgumentException("Socket này đã tồn tại. Hãy chọn trong danh sách.");
            fourSome.model.SocketTypes socket = new fourSome.model.SocketTypes();
            socket.setSocketName(name);
            socket.setStatus("ACTIVE");
            if (!dao.insert(socket)) throw new IllegalStateException("Không thể thêm Socket.");
            int id = 0;
            for (fourSome.model.SocketTypes item : dao.getAll()) {
                if (item.getSocketName() != null && item.getSocketName().equalsIgnoreCase(name)) {
                    id = item.getSocketId();
                    break;
                }
            }
            if (id <= 0) throw new IllegalStateException("Đã lưu nhưng không đọc lại được ID Socket.");
            response.getWriter().write(new com.google.gson.Gson().toJson(java.util.Map.of("ok", true, "id", id, "name", name)));
        } catch (Exception e) {
            response.getWriter().write(new com.google.gson.Gson().toJson(java.util.Map.of("ok", false, "message", e.getMessage() == null ? "Không thêm được Socket." : e.getMessage())));
        }
    }

    /** Thêm nhanh thương hiệu / danh mục từ combobox, trả JSON {ok,id,name | ok:false,message}. */
    private void quickAdd(HttpServletRequest request, HttpServletResponse response, boolean brand) throws IOException {
        response.setContentType("application/json;charset=UTF-8");
        String label = brand ? "thương hiệu" : "danh mục";
        try {
            String name = trimOrEmpty(request.getParameter("name"));
            if (name.isEmpty()) {
                throw new IllegalArgumentException("Vui lòng nhập tên " + label + ".");
            }
            if (name.length() > 100) {
                throw new IllegalArgumentException("Tên " + label + " tối đa 100 ký tự.");
            }
            int newId = 0;
            if (brand) {
                if (brandsDAO.checkNameExist(name, 0)) {
                    throw new IllegalArgumentException("Thương hiệu \"" + name + "\" đã tồn tại, hãy chọn trong danh sách.");
                }
                Brands b = new Brands();
                b.setBrandName(name);
                String country = trimOrEmpty(request.getParameter("country"));
                b.setCountry(country.isEmpty() ? null : country);
                b.setLogoUrl(null);
                if (!brandsDAO.insert(b)) {
                    throw new IllegalStateException("Không thêm được thương hiệu. Vui lòng thử lại.");
                }
                for (Brands x : brandsDAO.getAll()) {
                    if (x.getBrandName() != null && x.getBrandName().equalsIgnoreCase(name)) {
                        newId = x.getBrandId();
                        break;
                    }
                }
            } else {
                for (Categories c : categoriesDAO.getAll()) {
                    if (c.getCategoryName() != null && c.getCategoryName().equalsIgnoreCase(name)) {
                        throw new IllegalArgumentException("Danh mục \"" + name + "\" đã tồn tại, hãy chọn trong danh sách.");
                    }
                }
                String base = java.text.Normalizer.normalize(name, java.text.Normalizer.Form.NFD)
                        .replaceAll("\\p{M}", "").replace('đ', 'd').replace('Đ', 'D')
                        .toUpperCase().replaceAll("[^A-Z0-9]+", "_").replaceAll("^_+|_+$", "");
                if (base.isEmpty()) base = "CAT";
                if (base.length() > 30) base = base.substring(0, 30);
                String code = base;
                int n = 2;
                while (categoriesDAO.checkCodeExist(code, 0)) {
                    code = base + "_" + n++;
                }
                Categories c = new Categories();
                c.setCategoryCode(code);
                c.setCategoryName(name);
                c.setDescription(null);
                c.setIsRequiredInBuild(false);
                if (!categoriesDAO.insert(c)) {
                    throw new IllegalStateException("Không thêm được danh mục. Vui lòng thử lại.");
                }
                for (Categories x : categoriesDAO.getAll()) {
                    if (code.equals(x.getCategoryCode())) {
                        newId = x.getCategoryId();
                        break;
                    }
                }
            }
            if (newId <= 0) {
                throw new IllegalStateException("Đã thêm nhưng không đọc lại được " + label + ". Vui lòng tải lại trang.");
            }
            response.getWriter().write(new com.google.gson.Gson().toJson(java.util.Map.of("ok", true, "id", newId, "name", name)));
        } catch (Exception e) {
            response.getWriter().write("{\"ok\":false,\"message\":\"" + escapeJson(userMessage(e)) + "\"}");
        }
    }

    private void requireSpecWrite(boolean saved, String component, int partId) {
        if (!saved) {
            throw new IllegalStateException("Không lưu được thông số kỹ thuật " + component + ". Mọi thay đổi đã được hủy, vui lòng kiểm tra lại các ô thông số.");
        }
    }
    /**
     * Accept integer values serialized as either 8 or 8.0, but reject fractional values.
     * Number inputs can be populated from JSON decimals when editing existing products.
     */
    private int parseIntegerParameter(String raw, String label, int min, int max) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new IllegalArgumentException(label + " ph\u1ea3i l\u00e0 s\u1ed1 nguy\u00ean.");
        }
        try {
            int value = new java.math.BigDecimal(raw.trim()).intValueExact();
            if (value < min || value > max) {
                throw new IllegalArgumentException(label + " ph\u1ea3i t\u1eeb " + min + " \u0111\u1ebfn " + max + ".");
            }
            return value;
        } catch (NumberFormatException | ArithmeticException ex) {
            throw new IllegalArgumentException(label + " ph\u1ea3i l\u00e0 s\u1ed1 nguy\u00ean.", ex);
        }
    }
    private int parseOrDefault(String raw, int defVal) {
        if (raw == null || raw.trim().isEmpty()) return defVal;
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            return defVal;
        }
    }

    private double parseDoubleOrDefault(String raw, double defVal) {
        if (raw == null || raw.trim().isEmpty()) return defVal;
        try {
            return Double.parseDouble(raw.trim());
        } catch (NumberFormatException e) {
            return defVal;
        }
    }

    private Integer resolveSeriesId(HttpServletRequest request, int brandId) {
        String raw = request.getParameter("seriesId");
        if (raw == null || raw.trim().isEmpty()) return null;
        Integer seriesId = parseNullableInt(raw);
        if (seriesId == null || seriesId <= 0) {
            throw new IllegalArgumentException("Dòng sản phẩm không hợp lệ.");
        }
        for (fourSome.model.ProductSeries series : new ProductSeriesDAO().getAll()) {
            if (series.getSeriesId() != null && series.getSeriesId().equals(seriesId)
                    && series.getBrandId() != null && series.getBrandId() == brandId
                    && "ACTIVE".equalsIgnoreCase(series.getStatus())) {
                return seriesId;
            }
        }
        throw new IllegalArgumentException("Dòng sản phẩm phải thuộc đúng thương hiệu đang chọn và còn hoạt động.");
    }

    private Integer parseNullableInt(String raw) {
        if (raw == null || raw.trim().isEmpty()) return null;
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Double parseNullableDouble(String raw) {
        if (raw == null || raw.trim().isEmpty()) return null;
        try {
            return Double.parseDouble(raw.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private boolean parseBoolOrDefault(String raw, boolean defVal) {
        if (raw == null || raw.trim().isEmpty()) return defVal;
        String t = raw.trim().toLowerCase();
        return "1".equals(t) || "true".equals(t) || "yes".equals(t) || "on".equals(t);
    }

    private String buildPartSpecsJson(List<Parts> partsList) {
        StringBuilder root = new StringBuilder("{");
        if (partsList == null || partsList.isEmpty()) {
            return "{}";
        }
        java.util.Set<Integer> ids = new java.util.HashSet<>();
        for (Parts p : partsList) {
            if (p != null && p.getPartId() > 0) ids.add(p.getPartId());
        }
        if (ids.isEmpty()) return "{}";

        java.util.Map<Integer, java.util.Map<String, String>> specByPart = new java.util.HashMap<>();
        String[] tables = {
            "spec_cpu", "spec_mainboard", "spec_ram", "spec_vga", "spec_storage",
            "spec_psu", "spec_case", "spec_cooler", "spec_monitor", "spec_peripheral"
        };
        try {
            for(String tbl:tables)for(JsonElement element:JsonTableAccess.rows(tbl)){
                if(!element.isJsonObject())continue;JsonObject row=element.getAsJsonObject();
                int pid=row.has("part_id")&&!row.get("part_id").isJsonNull()?row.get("part_id").getAsInt():0;
                if(!ids.contains(pid))continue;
                java.util.Map<String,String> map=specByPart.computeIfAbsent(pid,k->new java.util.HashMap<>());
                for(java.util.Map.Entry<String,com.google.gson.JsonElement> entry:row.entrySet()){
                    if(entry.getValue()!=null&&!entry.getValue().isJsonNull())map.put(entry.getKey().toLowerCase(java.util.Locale.ROOT),entry.getValue().getAsString());
                }
            }
        }catch(Exception e){e.printStackTrace();}

        for (Parts part : partsList) {
            if (part != null && part.getCategoryId() == 1 && part.getGamingPerformanceScore() != null) {
                specByPart.computeIfAbsent(part.getPartId(), k -> new java.util.HashMap<>()).put("benchmark_score", String.valueOf(part.getGamingPerformanceScore()));
            }
        }

        for(Integer pid:ids){
            List<String> videos=mediaDAO.getVideosByPartId(pid);
            if(videos!=null&&!videos.isEmpty())specByPart.computeIfAbsent(pid,k->new java.util.HashMap<>()).put("video_url",videos.get(0));
        }

        boolean firstPart = true;
        for (Integer pid : ids) {
            java.util.Map<String, String> fields = specByPart.get(pid);
            if (fields == null || fields.isEmpty()) continue;
            if (!firstPart) root.append(",");
            firstPart = false;
            root.append("\"").append(pid).append("\":{");
            boolean firstField = true;
            for (java.util.Map.Entry<String, String> entry : fields.entrySet()) {
                if (!firstField) root.append(",");
                firstField = false;
                root.append("\"").append(escapeJson(entry.getKey())).append("\":\"")
                    .append(escapeJson(entry.getValue())).append("\"");
            }
            root.append("}");
        }
        root.append("}");
        return root.toString();
    }

    private String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", "\\r")
                .replace("\n", "\\n");
    }
}
