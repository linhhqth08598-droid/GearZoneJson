package minhtbth08199.controller;

import fourSome.model.PcBuilds;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import minhtbth08199.model.BuildPartItem;
import minhtbth08199.service.BuildPCService;

/** Xuất danh sách cấu hình CSV hoặc XLSX theo quyền sở hữu build hiện có. */
@WebServlet(name = "BuildExportServlet", urlPatterns = {"/build-export"})
public class BuildExportServlet extends HttpServlet {
    private final BuildPCService service = new BuildPCService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        int buildId;
        try {
            buildId = Integer.parseInt(request.getParameter("buildId"));
        } catch (RuntimeException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Mã cấu hình không hợp lệ");
            return;
        }
        PcBuilds build = service.get(buildId);
        if (build == null || !BuildPCServlet.canAccess(request, build)) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        String format = request.getParameter("format");
        if (format == null || format.isBlank()) {
            format = request.getParameter("type");
        }
        boolean wantXlsx = format != null && "xlsx".equalsIgnoreCase(format.trim());

        List<BuildPartItem> items = service.getSelectedParts(buildId);
        if (wantXlsx) {
            byte[] xlsxBytes = buildXlsx(build, items);
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setHeader("Content-Disposition", "attachment; filename=gearzone-build-" + buildId + ".xlsx");
            response.setContentLength(xlsxBytes.length);
            response.getOutputStream().write(xlsxBytes);
            response.getOutputStream().flush();
            return;
        }

        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=gearzone-build-" + buildId + ".csv");
        try (PrintWriter out = response.getWriter()) {
            out.write('\ufeff');
            out.println("Cấu hình," + csv(build.getBuildName()));
            out.println("Mã linh kiện,Tên linh kiện,Số lượng,Đơn giá,Thành tiền,Tồn khả dụng,Trạng thái tồn kho");
            for (BuildPartItem item : items) {
                long line = Math.round(item.getUnitPrice() * item.getQuantity());
                String stockStatus = item.getAvailableQuantity() >= item.getQuantity() ? "Đủ hàng" : "Thiếu hàng";
                out.println(item.getPartId() + "," + csv(item.getPartName()) + "," + item.getQuantity() + ","
                        + Math.round(item.getUnitPrice()) + "," + line + "," + item.getAvailableQuantity() + "," + csv(stockStatus));
            }
            long totalRounded = Math.round(build.getTotalPrice() == null ? 0 : build.getTotalPrice());
            out.println("Tổng tiền,,,," + totalRounded + ",,");
            if (build.getEstimatedBudget() != null) {
                out.println("Ngân sách dự kiến,,,," + Math.round(build.getEstimatedBudget()) + ",,");
            }
        }
    }

    private String csv(String value) {
        String safe = value == null ? "" : value;
        if (!safe.isEmpty() && "=+-@".indexOf(safe.charAt(0)) >= 0) safe = "'" + safe;
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }

    private byte[] buildXlsx(PcBuilds build, List<BuildPartItem> items) throws IOException {
        List<List<Cell>> rows = new ArrayList<>();
        rows.add(List.of(Cell.text("Cấu hình", 1), Cell.text(safeText(build.getBuildName()), 0)));
        rows.add(List.of(
                Cell.text("Mã linh kiện", 1),
                Cell.text("Tên linh kiện", 1),
                Cell.text("Số lượng", 1),
                Cell.text("Đơn giá", 1),
                Cell.text("Thành tiền", 1),
                Cell.text("Tồn khả dụng", 1),
                Cell.text("Trạng thái tồn kho", 1)
        ));
        for (BuildPartItem item : items) {
            long qty = item.getQuantity();
            long unitPrice = Math.round(item.getUnitPrice());
            long line = Math.round(item.getUnitPrice() * item.getQuantity());
            long avail = item.getAvailableQuantity();
            String stockStatus = avail >= qty ? "Đủ hàng" : "Thiếu hàng";
            rows.add(List.of(
                    Cell.number(item.getPartId()),
                    Cell.text(safeText(item.getPartName()), 0),
                    Cell.number(qty),
                    Cell.number(unitPrice),
                    Cell.number(line),
                    Cell.number(avail),
                    Cell.text(stockStatus, 0)
            ));
        }
        long total = Math.round(build.getTotalPrice() == null ? 0 : build.getTotalPrice());
        rows.add(List.of(
                Cell.text("Tổng tiền", 1),
                Cell.text("", 0),
                Cell.text("", 0),
                Cell.text("", 0),
                Cell.number(total),
                Cell.text("", 0),
                Cell.text("", 0)
        ));
        if (build.getEstimatedBudget() != null) {
            rows.add(List.of(
                    Cell.text("Ngân sách dự kiến", 1),
                    Cell.text("", 0),
                    Cell.text("", 0),
                    Cell.text("", 0),
                    Cell.number(Math.round(build.getEstimatedBudget())),
                    Cell.text("", 0),
                    Cell.text("", 0)
            ));
        }

        String sheetXml = buildSheetXml(rows);
        String contentTypesXml = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
                + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
                + "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
                + "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>"
                + "<Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>"
                + "<Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>"
                + "</Types>";
        String rootRelsXml = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/>"
                + "</Relationships>";
        String workbookXml = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">"
                + "<sheets><sheet name=\"CauHinhPC\" sheetId=\"1\" r:id=\"rId1\"/></sheets>"
                + "</workbook>";
        String workbookRelsXml = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet1.xml\"/>"
                + "<Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/>"
                + "</Relationships>";
        String stylesXml = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<styleSheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">"
                + "<fonts count=\"2\">"
                + "<font><sz val=\"11\"/><name val=\"Calibri\"/></font>"
                + "<font><b/><sz val=\"11\"/><name val=\"Calibri\"/></font>"
                + "</fonts>"
                + "<fills count=\"2\">"
                + "<fill><patternFill patternType=\"none\"/></fill>"
                + "<fill><patternFill patternType=\"gray125\"/></fill>"
                + "</fills>"
                + "<borders count=\"1\"><border><left/><right/><top/><bottom/><diagonal/></border></borders>"
                + "<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>"
                + "<cellXfs count=\"2\">"
                + "<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/>"
                + "<xf numFmtId=\"0\" fontId=\"1\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyFont=\"1\"/>"
                + "</cellXfs>"
                + "</styleSheet>";

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos, StandardCharsets.UTF_8)) {
            writeZipEntry(zos, "[Content_Types].xml", contentTypesXml);
            writeZipEntry(zos, "_rels/.rels", rootRelsXml);
            writeZipEntry(zos, "xl/workbook.xml", workbookXml);
            writeZipEntry(zos, "xl/_rels/workbook.xml.rels", workbookRelsXml);
            writeZipEntry(zos, "xl/styles.xml", stylesXml);
            writeZipEntry(zos, "xl/worksheets/sheet1.xml", sheetXml);
        }
        return baos.toByteArray();
    }

    private void writeZipEntry(ZipOutputStream zos, String name, String content) throws IOException {
        ZipEntry entry = new ZipEntry(name);
        zos.putNextEntry(entry);
        zos.write(content.getBytes(StandardCharsets.UTF_8));
        zos.closeEntry();
    }

    private String buildSheetXml(List<List<Cell>> rows) {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>");
        sb.append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">");
        sb.append("<sheetData>");
        for (int r = 0; r < rows.size(); r++) {
            int rowNum = r + 1;
            sb.append("<row r=\"").append(rowNum).append("\">");
            List<Cell> rowCells = rows.get(r);
            for (int c = 0; c < rowCells.size(); c++) {
                Cell cell = rowCells.get(c);
                String ref = colName(c) + rowNum;
                if (cell.isNumber) {
                    sb.append("<c r=\"").append(ref).append("\" s=\"").append(cell.styleId).append("\"><v>")
                            .append(cell.numValue).append("</v></c>");
                } else {
                    sb.append("<c r=\"").append(ref).append("\" t=\"inlineStr\" s=\"").append(cell.styleId).append("\"><is><t>")
                            .append(escapeXml(cell.textValue)).append("</t></is></c>");
                }
            }
            sb.append("</row>");
        }
        sb.append("</sheetData></worksheet>");
        return sb.toString();
    }

    private String safeText(String value) {
        String safe = value == null ? "" : value;
        if (!safe.isEmpty() && "=+-@".indexOf(safe.charAt(0)) >= 0) {
            return "'" + safe;
        }
        return safe;
    }

    private String colName(int idx) {
        StringBuilder name = new StringBuilder();
        int n = idx;
        while (n >= 0) {
            name.insert(0, (char) ('A' + (n % 26)));
            n = (n / 26) - 1;
        }
        return name.toString().toUpperCase(Locale.ROOT);
    }

    private String escapeXml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }

    private static final class Cell {
        final boolean isNumber;
        final String textValue;
        final long numValue;
        final int styleId;

        private Cell(boolean isNumber, String textValue, long numValue, int styleId) {
            this.isNumber = isNumber;
            this.textValue = textValue;
            this.numValue = numValue;
            this.styleId = styleId;
        }

        static Cell text(String v, int styleId) {
            return new Cell(false, v, 0L, styleId);
        }

        static Cell number(long v) {
            return new Cell(true, null, v, 0);
        }
    }
}
