package fourSome.model;


public class ProductSeries {

    private Integer seriesId;
    private Integer brandId;
    private String seriesName;
    private String status;
    private String brandName; // Tên thương hiệu để hiển thị, không lưu vào product_series.json.

    public ProductSeries() {}

    public Integer getSeriesId() { return seriesId; }
    public void setSeriesId(Integer seriesId) { this.seriesId = seriesId; }

    public Integer getBrandId() { return brandId; }
    public void setBrandId(Integer brandId) { this.brandId = brandId; }

    public String getSeriesName() { return seriesName; }
    public void setSeriesName(String seriesName) { this.seriesName = seriesName; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getBrandName() { return brandName; }
    public void setBrandName(String brandName) { this.brandName = brandName; }

}
