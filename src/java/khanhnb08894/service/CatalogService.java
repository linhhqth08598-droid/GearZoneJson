package khanhnb08894.service;

import fourSome.model.Brands;
import fourSome.model.Categories;
import fourSome.model.ProductSeries;
import fourSome.model.Users;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import khanhnb08894.dao.BrandsDAO;
import khanhnb08894.dao.CategoriesDAO;
import khanhnb08894.dao.ProductSeriesDAO;
import linhhqth08598.service.AuditLogService;

/** Catalog business logic. All catalog persistence is JSON-backed through DAOs. */
public class CatalogService {
    private final BrandsDAO brandsDAO = new BrandsDAO();
    private final CategoriesDAO categoriesDAO = new CategoriesDAO();
    private final ProductSeriesDAO productSeriesDAO = new ProductSeriesDAO();

    // --- Quản lý thương hiệu ---
    public List<Brands> getAllBrands() {
        return brandsDAO.getAll();
    }

    public String saveBrand(Brands brand, boolean isEdit, Users adminUser) {
        if (brand == null || brand.getBrandName() == null || brand.getBrandName().trim().isEmpty()) {
            return "Tên thương hiệu không được để trống!";
        }
        int excludeId = isEdit ? brand.getBrandId() : -1;
        if (brandsDAO.checkNameExist(brand.getBrandName(), excludeId)) {
            return "Tên thương hiệu đã tồn tại!";
        }
        boolean success = isEdit ? brandsDAO.update(brand) : brandsDAO.insert(brand);
        if (!success) return "Lỗi hệ thống khi lưu thương hiệu!";
        if (adminUser != null) {
            new AuditLogService().logAction(adminUser.getUserId(), isEdit ? "UPDATE_BRAND" : "INSERT_BRAND",
                    "brands", brand.getBrandId(),
                    "Admin đã " + (isEdit ? "cập nhật" : "thêm mới") + " thương hiệu: " + brand.getBrandName());
        }
        return null;
    }

    public String deleteBrand(int brandId, Users adminUser) {
        if (!brandsDAO.softDelete(brandId)) return "Lỗi hệ thống khi xóa thương hiệu!";
        if (adminUser != null) {
            new AuditLogService().logAction(adminUser.getUserId(), "DELETE_BRAND", "brands", brandId,
                    "Admin đã ẩn thương hiệu ID: " + brandId);
        }
        return null;
    }

    // --- Quản lý danh mục ---
    public List<Categories> getAllCategories() {
        return categoriesDAO.getAll();
    }

    public String saveCategory(Categories cat, boolean isEdit, Users adminUser) {
        if (cat == null || cat.getCategoryCode() == null || cat.getCategoryCode().trim().isEmpty()) {
            return "Mã danh mục không được để trống!";
        }
        if (cat.getCategoryName() == null || cat.getCategoryName().trim().isEmpty()) {
            return "Tên danh mục không được để trống!";
        }
        int excludeId = isEdit ? cat.getCategoryId() : -1;
        if (categoriesDAO.checkCodeExist(cat.getCategoryCode(), excludeId)) {
            return "Mã danh mục đã tồn tại!";
        }
        boolean success = isEdit ? categoriesDAO.update(cat) : categoriesDAO.insert(cat);
        if (!success) return "Lỗi hệ thống khi lưu danh mục!";
        if (adminUser != null) {
            new AuditLogService().logAction(adminUser.getUserId(), isEdit ? "UPDATE_CATEGORY" : "INSERT_CATEGORY",
                    "categories", cat.getCategoryId(),
                    "Admin đã " + (isEdit ? "cập nhật" : "thêm mới") + " danh mục: " + cat.getCategoryName());
        }
        return null;
    }

    public String deleteCategory(int categoryId, Users adminUser) {
        if (!categoriesDAO.softDelete(categoryId)) return "Lỗi hệ thống khi xóa danh mục!";
        if (adminUser != null) {
            new AuditLogService().logAction(adminUser.getUserId(), "DELETE_CATEGORY", "categories", categoryId,
                    "Admin đã ẩn danh mục ID: " + categoryId);
        }
        return null;
    }

    // --- Quản lý dòng sản phẩm ---
    public List<ProductSeries> getAllSeries() {
        List<ProductSeries> series = productSeriesDAO.getAll();
        Map<Integer, String> brandNames = new HashMap<>();
        for (Brands brand : brandsDAO.getAll()) {
            if (brand.getBrandId() != null) brandNames.put(brand.getBrandId(), brand.getBrandName());
        }
        for (ProductSeries item : series) {
            if (item.getBrandId() != null) item.setBrandName(brandNames.get(item.getBrandId()));
        }
        return series;
    }

    /** UC 22: thêm hoặc sửa dòng sản phẩm; trả null nếu thành công. */
    public String saveSeries(int seriesId, int brandId, String seriesName, Users adminUser) {
        if (brandId <= 0) return "Vui lòng chọn thương hiệu!";
        if (seriesName == null || seriesName.trim().isEmpty()) return "Tên dòng sản phẩm không được để trống!";
        if (seriesName.trim().length() > 100) return "Tên dòng sản phẩm tối đa 100 ký tự!";
        if (seriesId > 0) {
            if (!productSeriesDAO.update(seriesId, brandId, seriesName))
                return "Không thể cập nhật dòng sản phẩm. Hãy kiểm tra ID, thương hiệu hoặc tên bị trùng.";
            if (adminUser != null) new AuditLogService().logAction(adminUser.getUserId(),
                    "UPDATE_SERIES", "product_series", seriesId,
                    "Admin cập nhật dòng sản phẩm: " + seriesName.trim());
            return null;
        }
        if (productSeriesDAO.exists(brandId, seriesName)) return "Dòng sản phẩm này đã tồn tại trong thương hiệu!";
        if (!addSeries(brandId, seriesName, adminUser)) return "Lỗi hệ thống khi lưu dòng sản phẩm!";
        return null;
    }

    public String saveSeries(int brandId, String seriesName, Users adminUser) {
        return saveSeries(0, brandId, seriesName, adminUser);
    }

    public boolean addSeries(int brandId, String seriesName, Users adminUser) {
        if (brandId <= 0 || seriesName == null || seriesName.trim().isEmpty()
                || seriesName.trim().length() > 100) return false;
        boolean ok = productSeriesDAO.insert(brandId, seriesName);
        if (ok && adminUser != null) {
            new AuditLogService().logAction(adminUser.getUserId(), "INSERT_SERIES", "product_series", 0,
                    "Admin đã thêm dòng sản phẩm: " + seriesName.trim());
        }
        return ok;
    }
}
