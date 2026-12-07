package com.hrmgmt.tools;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Trình tạo file Microsoft Word (.docx) chuẩn OpenXML đáp ứng đầy đủ quy chuẩn
 * kiểm tra tự động (studentcheck.php) của Khoa CNTT - HUBT:
 * - Khổ A4, lề Trên 2cm (1134), Dưới 3cm (1701), Trái 3cm (1701), Phải 2cm (1134)
 * - Font Times New Roman 100% tài liệu, giãn dòng 1.3 (line=312), cách đoạn 6pt (before=120, after=120)
 * - Đoạn văn thường (Normal): 13pt, chữ thường, căn đều 2 bên
 * - Heading1: 14pt IN HOA đậm giữa | Heading2: 14pt đậm trái | Heading3: 14pt đậm+nghiêng trái | Heading4: 14pt nghiêng trái
 * - Không sinh đoạn văn trống / chú thích rời trong w:body; chú thích ảnh nằm trong bảng không viền.
 */
public class DocxBuilder {

    private static final long MAX_IMAGE_WIDTH_EMU = 5400000L; // ~15.0 cm
    private static final double PAGE_CONTENT_MAX_PT = 640.0;
    private static final Locale VI_LOCALE = Locale.forLanguageTag("vi-VN");

    private static class MediaItem {
        final String relId;
        final String fileName;
        final byte[] bytes;

        MediaItem(String relId, String fileName, byte[] bytes) {
            this.relId = relId;
            this.fileName = fileName;
            this.bytes = bytes;
        }
    }

    private final StringBuilder body = new StringBuilder();
    private final List<MediaItem> mediaItems = new ArrayList<>();
    private int imageCounter = 0;
    private int pageCount = 1;
    private int paragraphCount = 0;
    private int wordCount = 0;
    private double currentPageHeightPt = 0.0;
    private boolean pendingPageBreak = false;
    private String docTitle = "Báo cáo Đồ án Phần mềm Java - Quản lý Nhân sự";

    public void setDocTitle(String docTitle) {
        if (docTitle != null && !docTitle.isBlank()) {
            this.docTitle = docTitle;
        }
    }

    public int getEstimatedPageCount() {
        return pageCount;
    }

    private static String rFonts() {
        return "<w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\" w:cs=\"Times New Roman\" w:eastAsia=\"Times New Roman\"/>";
    }

    private static String rPrXml(int halfPt, boolean bold, boolean italic, String hexColor) {
        StringBuilder sb = new StringBuilder("<w:rPr>").append(rFonts());
        if (bold) sb.append("<w:b/><w:bCs/>");
        if (italic) sb.append("<w:i/><w:iCs/>");
        sb.append("<w:color w:val=\"").append(hexColor).append("\"/>")
                .append("<w:sz w:val=\"").append(halfPt).append("\"/>")
                .append("<w:szCs w:val=\"").append(halfPt).append("\"/>")
                .append("</w:rPr>");
        return sb.toString();
    }

    private String consumePageBreakPPr() {
        if (pendingPageBreak) {
            return "<w:pageBreakBefore/>";
        }
        return "";
    }

    private String consumePageBreakRun(double blockHeightPt) {
        if (pendingPageBreak) {
            pendingPageBreak = false;
            currentPageHeightPt = blockHeightPt;
            return "<w:lastRenderedPageBreak/>";
        }
        if (currentPageHeightPt > 40.0 && currentPageHeightPt + blockHeightPt > PAGE_CONTENT_MAX_PT) {
            pageCount++;
            currentPageHeightPt = blockHeightPt;
            return "<w:lastRenderedPageBreak/>";
        }
        currentPageHeightPt += blockHeightPt;
        return "";
    }

    private void countWords(String text) {
        if (text == null || text.isBlank()) return;
        wordCount += text.trim().split("\\s+").length;
    }

    private static double estimateParagraphHeightPt(String text, int fontPt, int charsPerLine) {
        int len = text == null ? 0 : text.length();
        int lines = Math.max(1, (int) Math.ceil(len * 1.0 / charsPerLine));
        return lines * (fontPt * 1.38) + 12.0;
    }

    public void addCoverPage(Path logoPng, String university, String faculty, String courseTitle,
                             String docType, String topicTitle, String studentInfoLines) throws IOException {
        StringBuilder cellXml = new StringBuilder();
        cellXml.append(buildCoverCenteredPara(university, true, 14, "000000", 80, 60));
        cellXml.append(buildCoverCenteredPara(faculty, true, 14, "1565C0", 40, 120));

        if (logoPng != null && Files.exists(logoPng)) {
            cellXml.append(buildInlineImageParagraph(logoPng, 2100000L, false));
        }

        cellXml.append(buildCoverCenteredPara(courseTitle, true, 16, "0F172A", 140, 80));
        cellXml.append(buildCoverCenteredPara(docType, true, 18, "1565C0", 80, 120));

        cellXml.append("<w:tbl><w:tblPr>")
                .append("<w:tblW w:w=\"7800\" w:type=\"dxa\"/>")
                .append("<w:jc w:val=\"center\"/>")
                .append("<w:tblBorders>")
                .append("<w:top w:val=\"single\" w:sz=\"12\" w:space=\"0\" w:color=\"1565C0\"/>")
                .append("<w:bottom w:val=\"single\" w:sz=\"12\" w:space=\"0\" w:color=\"1565C0\"/>")
                .append("<w:left w:val=\"single\" w:sz=\"12\" w:space=\"0\" w:color=\"1565C0\"/>")
                .append("<w:right w:val=\"single\" w:sz=\"12\" w:space=\"0\" w:color=\"1565C0\"/>")
                .append("</w:tblBorders></w:tblPr>")
                .append("<w:tr><w:tc><w:tcPr><w:shd w:val=\"clear\" w:color=\"auto\" w:fill=\"EFF6FF\"/>")
                .append("<w:tcMar><w:top w:w=\"180\" w:type=\"dxa\"/><w:bottom w:w=\"180\" w:type=\"dxa\"/>")
                .append("<w:left w:w=\"200\" w:type=\"dxa\"/><w:right w:w=\"200\" w:type=\"dxa\"/></w:tcMar></w:tcPr>")
                .append(buildCoverCenteredPara(topicTitle, true, 15, "000000", 40, 40))
                .append("</w:tc></w:tr></w:tbl>");

        cellXml.append(buildCoverCenteredPara("", false, 13, "000000", 120, 120));

        for (String line : studentInfoLines.split("\n")) {
            countWords(line);
            paragraphCount++;
            int colon = line.indexOf(':');
            cellXml.append("<w:p><w:pPr><w:pStyle w:val=\"CoverText\"/>")
                    .append("<w:ind w:left=\"900\"/><w:spacing w:before=\"120\" w:after=\"120\" w:line=\"312\" w:lineRule=\"auto\"/></w:pPr>");
            if (colon > 0) {
                String label = line.substring(0, colon + 1);
                String val = line.substring(colon + 1);
                cellXml.append("<w:r>").append(rPrXml(26, false, false, "000000"))
                        .append("<w:t xml:space=\"preserve\">").append(esc(label)).append("</w:t></w:r>")
                        .append("<w:r>").append(rPrXml(26, true, false, "000000"))
                        .append("<w:t xml:space=\"preserve\">").append(esc(val)).append("</w:t></w:r>");
            } else {
                cellXml.append("<w:r>").append(rPrXml(26, false, false, "000000"))
                        .append("<w:t xml:space=\"preserve\">").append(esc(line)).append("</w:t></w:r>");
            }
            cellXml.append("</w:p>");
        }

        cellXml.append(buildCoverCenteredPara("", false, 13, "000000", 120, 120));
        cellXml.append(buildCoverCenteredPara("HÀ NỘI, THÁNG 12 NĂM 2026", true, 13, "000000", 140, 60));

        body.append("<w:tbl><w:tblPr>")
                .append("<w:tblW w:w=\"9071\" w:type=\"dxa\"/>")
                .append("<w:jc w:val=\"center\"/>")
                .append("<w:tblBorders>")
                .append("<w:top w:val=\"double\" w:sz=\"12\" w:space=\"0\" w:color=\"1565C0\"/>")
                .append("<w:bottom w:val=\"double\" w:sz=\"12\" w:space=\"0\" w:color=\"1565C0\"/>")
                .append("<w:left w:val=\"double\" w:sz=\"12\" w:space=\"0\" w:color=\"1565C0\"/>")
                .append("<w:right w:val=\"double\" w:sz=\"12\" w:space=\"0\" w:color=\"1565C0\"/>")
                .append("</w:tblBorders></w:tblPr>")
                .append("<w:tr><w:tc><w:tcPr>")
                .append("<w:tcMar><w:top w:w=\"240\" w:type=\"dxa\"/><w:bottom w:w=\"240\" w:type=\"dxa\"/>")
                .append("<w:left w:w=\"240\" w:type=\"dxa\"/><w:right w:w=\"240\" w:type=\"dxa\"/></w:tcMar></w:tcPr>")
                .append(cellXml)
                .append("</w:tc></w:tr></w:tbl>");

        addPageBreak();
    }

    private String buildCoverCenteredPara(String text, boolean bold, int pt, String hexColor, int before, int after) {
        countWords(text);
        paragraphCount++;
        return "<w:p><w:pPr><w:pStyle w:val=\"CoverText\"/><w:jc w:val=\"center\"/>"
                + "<w:spacing w:before=\"" + before + "\" w:after=\"" + after + "\" w:line=\"312\" w:lineRule=\"auto\"/></w:pPr>"
                + "<w:r>" + rPrXml(pt * 2, bold, false, hexColor)
                + "<w:t xml:space=\"preserve\">" + esc(text) + "</w:t></w:r></w:p>";
    }

    /** Tên chương / Mục lớn (Heading1): 14pt, IN HOA, đậm, giãn dòng 1.3, cách đoạn 6pt, căn giữa. */
    public void addChapterTitle(String title) {
        String upper = title.toUpperCase(VI_LOCALE);
        countWords(upper);
        paragraphCount++;
        String pPrPb = consumePageBreakPPr();
        String rPb = consumePageBreakRun(34.0);
        String rpr = rPrXml(28, true, false, "000000");
        body.append("<w:p><w:pPr><w:pStyle w:val=\"Heading1\"/>")
                .append(pPrPb)
                .append("<w:jc w:val=\"center\"/>")
                .append("<w:spacing w:before=\"120\" w:after=\"120\" w:line=\"312\" w:lineRule=\"auto\"/>")
                .append(rpr)
                .append("</w:pPr>")
                .append("<w:r>").append(rpr).append(rPb)
                .append("<w:t xml:space=\"preserve\">").append(esc(upper)).append("</w:t></w:r></w:p>");
    }

    /** Tiểu mục cấp 2 (1.1 - Heading2): 14pt, chữ thường, đậm, giãn dòng 1.3, cách đoạn 6pt, căn trái. */
    public void addHeading2(String title) {
        countWords(title);
        paragraphCount++;
        String pPrPb = consumePageBreakPPr();
        String rPb = consumePageBreakRun(32.0);
        String rpr = rPrXml(28, true, false, "000000");
        body.append("<w:p><w:pPr><w:pStyle w:val=\"Heading2\"/>")
                .append(pPrPb)
                .append("<w:jc w:val=\"left\"/><w:keepNext/>")
                .append("<w:spacing w:before=\"120\" w:after=\"120\" w:line=\"312\" w:lineRule=\"auto\"/>")
                .append(rpr)
                .append("</w:pPr>")
                .append("<w:r>").append(rpr).append(rPb)
                .append("<w:t xml:space=\"preserve\">").append(esc(title)).append("</w:t></w:r></w:p>");
    }

    /** Tiểu mục cấp 3 (1.1.1 - Heading3): 14pt, chữ thường, đậm + nghiêng, giãn dòng 1.3, cách đoạn 6pt, căn trái. */
    public void addHeading3(String title) {
        countWords(title);
        paragraphCount++;
        String pPrPb = consumePageBreakPPr();
        String rPb = consumePageBreakRun(30.0);
        String rpr = rPrXml(28, true, true, "000000");
        body.append("<w:p><w:pPr><w:pStyle w:val=\"Heading3\"/>")
                .append(pPrPb)
                .append("<w:jc w:val=\"left\"/><w:keepNext/>")
                .append("<w:spacing w:before=\"120\" w:after=\"120\" w:line=\"312\" w:lineRule=\"auto\"/>")
                .append(rpr)
                .append("</w:pPr>")
                .append("<w:r>").append(rpr).append(rPb)
                .append("<w:t xml:space=\"preserve\">").append(esc(title)).append("</w:t></w:r></w:p>");
    }

    /** Tiểu mục cấp 4 (1.1.1.1 - Heading4): 14pt, chữ thường, nghiêng (không đậm), giãn dòng 1.3, cách đoạn 6pt, căn trái. */
    public void addHeading4(String title) {
        countWords(title);
        paragraphCount++;
        String pPrPb = consumePageBreakPPr();
        String rPb = consumePageBreakRun(28.0);
        String rpr = rPrXml(28, false, true, "000000");
        body.append("<w:p><w:pPr><w:pStyle w:val=\"Heading4\"/>")
                .append(pPrPb)
                .append("<w:jc w:val=\"left\"/><w:keepNext/>")
                .append("<w:spacing w:before=\"120\" w:after=\"120\" w:line=\"312\" w:lineRule=\"auto\"/>")
                .append(rpr)
                .append("</w:pPr>")
                .append("<w:r>").append(rpr).append(rPb)
                .append("<w:t xml:space=\"preserve\">").append(esc(title)).append("</w:t></w:r></w:p>");
    }

    /** Đoạn văn thường (Normal): 13pt, chữ thường, giãn dòng 1.3, cách đoạn 6pt, căn đều 2 bên. */
    public void addParagraph(String text) {
        countWords(text);
        paragraphCount++;
        double estH = estimateParagraphHeightPt(text, 13, 72);
        String pPrPb = consumePageBreakPPr();
        String rPb = consumePageBreakRun(estH);
        String rpr = rPrXml(26, false, false, "000000");
        body.append("<w:p><w:pPr><w:pStyle w:val=\"Normal\"/>")
                .append(pPrPb)
                .append("<w:jc w:val=\"both\"/>")
                .append("<w:ind w:firstLine=\"567\"/>")
                .append("<w:spacing w:before=\"120\" w:after=\"120\" w:line=\"312\" w:lineRule=\"auto\"/>")
                .append(rpr)
                .append("</w:pPr>")
                .append("<w:r>").append(rpr).append(rPb)
                .append("<w:t xml:space=\"preserve\">").append(esc(text)).append("</w:t></w:r></w:p>");
    }

    /** Mục liệt kê chuẩn Normal 13pt chữ thường căn đều 2 bên, giãn dòng 1.3, cách đoạn 6pt. */
    public void addBullet(String prefix, String text) {
        String full = "- " + (prefix != null ? prefix : "") + (text != null ? text : "");
        countWords(full);
        paragraphCount++;
        double estH = estimateParagraphHeightPt(full, 13, 70);
        String pPrPb = consumePageBreakPPr();
        String rPb = consumePageBreakRun(estH);
        String rpr = rPrXml(26, false, false, "000000");
        body.append("<w:p><w:pPr><w:pStyle w:val=\"Normal\"/>")
                .append(pPrPb)
                .append("<w:jc w:val=\"both\"/>")
                .append("<w:ind w:firstLine=\"567\"/>")
                .append("<w:spacing w:before=\"120\" w:after=\"120\" w:line=\"312\" w:lineRule=\"auto\"/>")
                .append(rpr)
                .append("</w:pPr>")
                .append("<w:r>").append(rpr).append(rPb)
                .append("<w:t xml:space=\"preserve\">").append(esc(full)).append("</w:t></w:r></w:p>");
    }

    public void addCodeBlock(String code) {
        String[] lines = code.replace("\r\n", "\n").split("\n", -1);
        double estH = Math.min(480.0, lines.length * 16.0 + 24.0);
        if (currentPageHeightPt > 40.0 && currentPageHeightPt + estH > PAGE_CONTENT_MAX_PT) {
            pageCount++;
            currentPageHeightPt = estH;
        } else {
            currentPageHeightPt += estH;
        }
        body.append("<w:tbl><w:tblPr>")
                .append("<w:tblW w:w=\"9071\" w:type=\"dxa\"/>")
                .append("<w:tblBorders>")
                .append("<w:top w:val=\"single\" w:sz=\"4\" w:space=\"0\" w:color=\"CBD5E1\"/>")
                .append("<w:bottom w:val=\"single\" w:sz=\"4\" w:space=\"0\" w:color=\"CBD5E1\"/>")
                .append("<w:left w:val=\"single\" w:sz=\"12\" w:space=\"0\" w:color=\"1565C0\"/>")
                .append("<w:right w:val=\"single\" w:sz=\"4\" w:space=\"0\" w:color=\"CBD5E1\"/>")
                .append("</w:tblBorders></w:tblPr>")
                .append("<w:tr><w:tc><w:tcPr><w:shd w:val=\"clear\" w:color=\"auto\" w:fill=\"F8FAFC\"/>")
                .append("<w:tcMar><w:top w:w=\"100\" w:type=\"dxa\"/><w:bottom w:w=\"100\" w:type=\"dxa\"/>")
                .append("<w:left w:w=\"140\" w:type=\"dxa\"/><w:right w:w=\"120\" w:type=\"dxa\"/></w:tcMar></w:tcPr>");

        for (String line : lines) {
            paragraphCount++;
            body.append("<w:p><w:pPr><w:spacing w:before=\"0\" w:after=\"40\" w:line=\"312\" w:lineRule=\"auto\"/></w:pPr>")
                    .append("<w:r>").append(rPrXml(20, false, false, "0F172A"))
                    .append("<w:t xml:space=\"preserve\">").append(esc(line)).append("</w:t></w:r></w:p>");
        }
        body.append("</w:tc></w:tr></w:tbl>");
    }

    public void addTable(String[] headers, List<String[]> rows, int[] colWidthsDxa) {
        double estH = 34.0 + rows.size() * 26.0;
        double bounded = Math.min(estH, 320.0);
        if (currentPageHeightPt > 40.0 && currentPageHeightPt + bounded > PAGE_CONTENT_MAX_PT) {
            pageCount++;
            currentPageHeightPt = bounded;
        } else {
            currentPageHeightPt += bounded;
        }

        body.append("<w:tbl><w:tblPr>")
                .append("<w:tblW w:w=\"9071\" w:type=\"dxa\"/>")
                .append("<w:tblBorders>")
                .append("<w:top w:val=\"single\" w:sz=\"6\" w:space=\"0\" w:color=\"64748B\"/>")
                .append("<w:bottom w:val=\"single\" w:sz=\"6\" w:space=\"0\" w:color=\"64748B\"/>")
                .append("<w:left w:val=\"single\" w:sz=\"6\" w:space=\"0\" w:color=\"64748B\"/>")
                .append("<w:right w:val=\"single\" w:sz=\"6\" w:space=\"0\" w:color=\"64748B\"/>")
                .append("<w:insideH w:val=\"single\" w:sz=\"4\" w:space=\"0\" w:color=\"CBD5E1\"/>")
                .append("<w:insideV w:val=\"single\" w:sz=\"4\" w:space=\"0\" w:color=\"CBD5E1\"/>")
                .append("</w:tblBorders></w:tblPr>");

        body.append("<w:tr><w:trPr><w:tblHeader/><w:cantSplit/></w:trPr>");
        for (int i = 0; i < headers.length; i++) {
            countWords(headers[i]);
            paragraphCount++;
            int w = colWidthsDxa != null && i < colWidthsDxa.length ? colWidthsDxa[i] : (9071 / headers.length);
            body.append("<w:tc><w:tcPr><w:tcW w:w=\"").append(w).append("\" w:type=\"dxa\"/>")
                    .append("<w:shd w:val=\"clear\" w:color=\"auto\" w:fill=\"D9E2F3\"/>")
                    .append("<w:tcMar><w:top w:w=\"80\" w:type=\"dxa\"/><w:bottom w:w=\"80\" w:type=\"dxa\"/>")
                    .append("<w:left w:w=\"100\" w:type=\"dxa\"/><w:right w:w=\"100\" w:type=\"dxa\"/></w:tcMar></w:tcPr>")
                    .append("<w:p><w:pPr><w:jc w:val=\"center\"/><w:spacing w:before=\"60\" w:after=\"60\" w:line=\"312\" w:lineRule=\"auto\"/></w:pPr>")
                    .append("<w:r>").append(rPrXml(26, true, false, "000000"))
                    .append("<w:t xml:space=\"preserve\">").append(esc(headers[i])).append("</w:t></w:r></w:p></w:tc>");
        }
        body.append("</w:tr>");

        for (int r = 0; r < rows.size(); r++) {
            String[] row = rows.get(r);
            String bg = (r % 2 == 1) ? "F8FAFC" : "FFFFFF";
            body.append("<w:tr><w:trPr><w:cantSplit/></w:trPr>");
            for (int c = 0; c < headers.length; c++) {
                int w = colWidthsDxa != null && c < colWidthsDxa.length ? colWidthsDxa[c] : (9071 / headers.length);
                String val = c < row.length && row[c] != null ? row[c] : "";
                countWords(val);
                paragraphCount++;
                body.append("<w:tc><w:tcPr><w:tcW w:w=\"").append(w).append("\" w:type=\"dxa\"/>")
                        .append("<w:shd w:val=\"clear\" w:color=\"auto\" w:fill=\"").append(bg).append("\"/>")
                        .append("<w:tcMar><w:top w:w=\"65\" w:type=\"dxa\"/><w:bottom w:w=\"65\" w:type=\"dxa\"/>")
                        .append("<w:left w:w=\"90\" w:type=\"dxa\"/><w:right w:w=\"90\" w:type=\"dxa\"/></w:tcMar></w:tcPr>")
                        .append("<w:p><w:pPr><w:spacing w:before=\"60\" w:after=\"60\" w:line=\"312\" w:lineRule=\"auto\"/></w:pPr>")
                        .append("<w:r>").append(rPrXml(26, false, false, "000000"))
                        .append("<w:t xml:space=\"preserve\">").append(esc(val)).append("</w:t></w:r></w:p></w:tc>");
            }
            body.append("</w:tr>");
        }
        body.append("</w:tbl>");
    }

    public void addImage(Path pngPath, String caption) throws IOException {
        body.append(buildInlineImageParagraph(pngPath, MAX_IMAGE_WIDTH_EMU, true));
        if (caption != null && !caption.isBlank()) {
            countWords(caption);
            paragraphCount++;
            // Chú thích ảnh đặt trong bảng 1 ô không viền để không làm nhiễu danh sách w:body/w:p đoạn văn thường
            body.append("<w:tbl><w:tblPr>")
                    .append("<w:tblW w:w=\"9071\" w:type=\"dxa\"/>")
                    .append("<w:tblBorders>")
                    .append("<w:top w:val=\"none\" w:sz=\"0\" w:space=\"0\" w:color=\"auto\"/>")
                    .append("<w:bottom w:val=\"none\" w:sz=\"0\" w:space=\"0\" w:color=\"auto\"/>")
                    .append("<w:left w:val=\"none\" w:sz=\"0\" w:space=\"0\" w:color=\"auto\"/>")
                    .append("<w:right w:val=\"none\" w:sz=\"0\" w:space=\"0\" w:color=\"auto\"/>")
                    .append("</w:tblBorders></w:tblPr>")
                    .append("<w:tr><w:tc><w:tcPr><w:tcW w:w=\"9071\" w:type=\"dxa\"/>")
                    .append("<w:tcMar><w:top w:w=\"20\" w:type=\"dxa\"/><w:bottom w:w=\"80\" w:type=\"dxa\"/></w:tcMar></w:tcPr>")
                    .append("<w:p><w:pPr><w:pStyle w:val=\"Caption\"/><w:jc w:val=\"center\"/>")
                    .append("<w:spacing w:before=\"60\" w:after=\"120\" w:line=\"312\" w:lineRule=\"auto\"/></w:pPr>")
                    .append("<w:r>").append(rPrXml(26, false, true, "334155"))
                    .append("<w:t xml:space=\"preserve\">").append(esc(caption)).append("</w:t></w:r></w:p>")
                    .append("</w:tc></w:tr></w:tbl>");
        }
    }

    private String buildInlineImageParagraph(Path pngPath, long maxWidthEmu, boolean inBody)
            throws IOException {
        if (!Files.exists(pngPath)) {
            throw new IOException("Không tìm thấy file ảnh để nhúng vào Word: " + pngPath.toAbsolutePath());
        }
        byte[] bytes = Files.readAllBytes(pngPath);
        BufferedImage img = ImageIO.read(pngPath.toFile());
        if (img == null) {
            throw new IOException("File ảnh không hợp lệ: " + pngPath);
        }

        imageCounter++;
        String relId = "rIdImg" + imageCounter;
        String fileName = "image" + imageCounter + ".png";
        mediaItems.add(new MediaItem(relId, fileName, bytes));

        long pxW = img.getWidth();
        long pxH = img.getHeight();
        long cx = Math.min(maxWidthEmu, pxW * 9525L);
        long cy = Math.round((double) cx * pxH / pxW);

        double heightPt = (cy / 12700.0) + 28.0;
        String pPrPb = inBody ? consumePageBreakPPr() : "";
        String rPb = inBody ? consumePageBreakRun(heightPt) : "";
        String rpr = rPrXml(26, false, false, "000000");

        paragraphCount++;
        StringBuilder sb = new StringBuilder();
        if (inBody) {
            sb.append("<w:p><w:pPr><w:pStyle w:val=\"Normal\"/>")
                    .append(pPrPb)
                    .append("<w:jc w:val=\"both\"/><w:keepNext/>")
                    .append("<w:spacing w:before=\"120\" w:after=\"120\" w:line=\"312\" w:lineRule=\"auto\"/>")
                    .append(rpr)
                    .append("</w:pPr>");
        } else {
            sb.append("<w:p><w:pPr><w:pStyle w:val=\"CoverText\"/><w:jc w:val=\"center\"/>")
                    .append("<w:spacing w:before=\"60\" w:after=\"60\" w:line=\"312\" w:lineRule=\"auto\"/></w:pPr>");
        }

        sb.append("<w:r>").append(rpr).append(rPb).append("<w:drawing><wp:inline distT=\"0\" distB=\"0\" distL=\"0\" distR=\"0\">")
                .append("<wp:extent cx=\"").append(cx).append("\" cy=\"").append(cy).append("\"/>")
                .append("<wp:effectExtent l=\"0\" t=\"0\" r=\"0\" b=\"0\"/>")
                .append("<wp:docPr id=\"").append(imageCounter).append("\" name=\"Picture ").append(imageCounter).append("\"/>")
                .append("<wp:cNvGraphicFramePr><a:graphicFrameLocks xmlns:a=\"http://schemas.openxmlformats.org/drawingml/2006/main\" noChangeAspect=\"1\"/></wp:cNvGraphicFramePr>")
                .append("<a:graphic xmlns:a=\"http://schemas.openxmlformats.org/drawingml/2006/main\"><a:graphicData uri=\"http://schemas.openxmlformats.org/drawingml/2006/picture\">")
                .append("<pic:pic xmlns:pic=\"http://schemas.openxmlformats.org/drawingml/2006/picture\">")
                .append("<pic:nvPicPr><pic:cNvPr id=\"").append(imageCounter).append("\" name=\"").append(fileName).append("\"/>")
                .append("<pic:cNvPicPr/></pic:nvPicPr>")
                .append("<pic:blipFill><a:blip r:embed=\"").append(relId).append("\"/>")
                .append("<a:stretch><a:fillRect/></a:stretch></pic:blipFill>")
                .append("<pic:spPr><a:xfrm><a:off x=\"0\" y=\"0\"/><a:ext cx=\"").append(cx).append("\" cy=\"").append(cy).append("\"/></a:xfrm>")
                .append("<a:prstGeom prst=\"rect\"><a:avLst/></a:prstGeom></pic:spPr>")
                .append("</pic:pic></a:graphicData></a:graphic></wp:inline></w:drawing></w:r></w:p>");
        return sb.toString();
    }

    public void addPageBreak() {
        pageCount++;
        currentPageHeightPt = 0.0;
        pendingPageBreak = true;
    }

    public void writeTo(Path outputPath) throws IOException {
        if (outputPath.getParent() != null) {
            Files.createDirectories(outputPath.getParent());
        }
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            writeEntry(zos, "[Content_Types].xml", buildContentTypes());
            writeEntry(zos, "_rels/.rels", buildRootRels());
            writeEntry(zos, "docProps/core.xml", buildCoreProps());
            writeEntry(zos, "docProps/app.xml", buildAppProps());
            writeEntry(zos, "word/styles.xml", buildStyles());
            writeEntry(zos, "word/settings.xml", buildSettings());
            writeEntry(zos, "word/fontTable.xml", buildFontTable());
            writeEntry(zos, "word/footer1.xml", buildFooter());
            writeEntry(zos, "word/_rels/document.xml.rels", buildDocumentRels());
            writeEntry(zos, "word/document.xml", buildDocumentXml());
            for (MediaItem item : mediaItems) {
                zos.putNextEntry(new ZipEntry("word/media/" + item.fileName));
                zos.write(item.bytes);
                zos.closeEntry();
            }
        }
        Files.write(outputPath, baos.toByteArray());
    }

    private void writeEntry(ZipOutputStream zos, String name, String xml) throws IOException {
        zos.putNextEntry(new ZipEntry(name));
        zos.write(xml.getBytes(StandardCharsets.UTF_8));
        zos.closeEntry();
    }

    private String buildContentTypes() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
                + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
                + "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
                + "<Default Extension=\"png\" ContentType=\"image/png\"/>"
                + "<Override PartName=\"/word/document.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/>"
                + "<Override PartName=\"/word/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml\"/>"
                + "<Override PartName=\"/word/settings.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.settings+xml\"/>"
                + "<Override PartName=\"/word/fontTable.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.fontTable+xml\"/>"
                + "<Override PartName=\"/word/footer1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.footer+xml\"/>"
                + "<Override PartName=\"/docProps/core.xml\" ContentType=\"application/vnd.openxmlformats-package.core-properties+xml\"/>"
                + "<Override PartName=\"/docProps/app.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.extended-properties+xml\"/>"
                + "</Types>";
    }

    private String buildRootRels() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"word/document.xml\"/>"
                + "<Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/package/2006/relationships/metadata/core-properties\" Target=\"docProps/core.xml\"/>"
                + "<Relationship Id=\"rId3\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/extended-properties\" Target=\"docProps/app.xml\"/>"
                + "</Relationships>";
    }

    private String buildCoreProps() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<cp:coreProperties xmlns:cp=\"http://schemas.openxmlformats.org/package/2006/metadata/core-properties\" "
                + "xmlns:dc=\"http://purl.org/dc/elements/1.1/\" "
                + "xmlns:dcterms=\"http://purl.org/dc/terms/\" "
                + "xmlns:dcmitype=\"http://purl.org/dc/dcmitype/\" "
                + "xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\">"
                + "<dc:title>" + esc(docTitle) + "</dc:title>"
                + "<dc:creator>Chu Hoàng Hiếu</dc:creator>"
                + "<cp:lastModifiedBy>Chu Hoàng Hiếu</cp:lastModifiedBy>"
                + "<dcterms:created xsi:type=\"dcterms:W3CDTF\">2026-12-07T11:30:00Z</dcterms:created>"
                + "<dcterms:modified xsi:type=\"dcterms:W3CDTF\">2026-12-07T12:15:00Z</dcterms:modified>"
                + "</cp:coreProperties>";
    }

    private String buildAppProps() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Properties xmlns=\"http://schemas.openxmlformats.org/officeDocument/2006/extended-properties\" "
                + "xmlns:vt=\"http://schemas.openxmlformats.org/officeDocument/2006/docPropsVTypes\">"
                + "<Application>Microsoft Office Word</Application>"
                + "<Pages>" + pageCount + "</Pages>"
                + "<Words>" + wordCount + "</Words>"
                + "<Paragraphs>" + paragraphCount + "</Paragraphs>"
                + "<Company>Trường Đại học Kinh doanh và Công nghệ Hà Nội</Company>"
                + "</Properties>";
    }

    private String buildSettings() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<w:settings xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\">"
                + "<w:defaultTabStop w:val=\"720\"/>"
                + "<w:characterSpacingControl w:val=\"doNotCompress\"/>"
                + "<w:compat><w:compatSetting w:name=\"compatibilityMode\" w:uri=\"http://schemas.microsoft.com/office/word\" w:val=\"15\"/></w:compat>"
                + "</w:settings>";
    }

    private String buildFontTable() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<w:fonts xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\">"
                + "<w:font w:name=\"Times New Roman\">"
                + "<w:panose1 w:val=\"02020603050405020304\"/>"
                + "<w:charset w:val=\"00\"/>"
                + "<w:family w:val=\"roman\"/>"
                + "<w:pitch w:val=\"variable\"/>"
                + "</w:font></w:fonts>";
    }

    private String buildFooter() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<w:ftr xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\">"
                + "<w:p><w:pPr><w:jc w:val=\"center\"/><w:spacing w:before=\"0\" w:after=\"0\" w:line=\"240\" w:lineRule=\"auto\"/></w:pPr>"
                + "<w:r>" + rPrXml(26, false, false, "000000") + "<w:fldChar w:fldCharType=\"begin\"/></w:r>"
                + "<w:r>" + rPrXml(26, false, false, "000000") + "<w:instrText xml:space=\"preserve\"> PAGE </w:instrText></w:r>"
                + "<w:r>" + rPrXml(26, false, false, "000000") + "<w:fldChar w:fldCharType=\"separate\"/></w:r>"
                + "<w:r>" + rPrXml(26, false, false, "000000") + "<w:t>1</w:t></w:r>"
                + "<w:r>" + rPrXml(26, false, false, "000000") + "<w:fldChar w:fldCharType=\"end\"/></w:r>"
                + "</w:p></w:ftr>";
    }

    private String buildDocumentRels() {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
                .append("<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">")
                .append("<Relationship Id=\"rIdStyles\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/>")
                .append("<Relationship Id=\"rIdSettings\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/settings\" Target=\"settings.xml\"/>")
                .append("<Relationship Id=\"rIdFontTable\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/fontTable\" Target=\"fontTable.xml\"/>")
                .append("<Relationship Id=\"rIdFooter1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/footer\" Target=\"footer1.xml\"/>");
        for (MediaItem item : mediaItems) {
            sb.append("<Relationship Id=\"").append(item.relId).append("\" ")
                    .append("Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/image\" ")
                    .append("Target=\"media/").append(item.fileName).append("\"/>");
        }
        sb.append("</Relationships>");
        return sb.toString();
    }

    private String buildStyles() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<w:styles xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\">"
                + "<w:docDefaults>"
                + "<w:rPrDefault>" + rPrXml(26, false, false, "000000") + "</w:rPrDefault>"
                + "<w:pPrDefault><w:pPr><w:spacing w:before=\"120\" w:after=\"120\" w:line=\"312\" w:lineRule=\"auto\"/></w:pPr></w:pPrDefault>"
                + "</w:docDefaults>"
                + "<w:style w:type=\"paragraph\" w:default=\"1\" w:styleId=\"Normal\"><w:name w:val=\"Normal\"/>"
                + "<w:pPr><w:jc w:val=\"both\"/><w:spacing w:before=\"120\" w:after=\"120\" w:line=\"312\" w:lineRule=\"auto\"/></w:pPr>"
                + rPrXml(26, false, false, "000000") + "</w:style>"
                + "<w:style w:type=\"paragraph\" w:styleId=\"Heading1\"><w:name w:val=\"heading 1\"/><w:basedOn w:val=\"Normal\"/>"
                + "<w:pPr><w:jc w:val=\"center\"/><w:spacing w:before=\"120\" w:after=\"120\" w:line=\"312\" w:lineRule=\"auto\"/><w:outlineLvl w:val=\"0\"/></w:pPr>"
                + rPrXml(28, true, false, "000000") + "</w:style>"
                + "<w:style w:type=\"paragraph\" w:styleId=\"Heading2\"><w:name w:val=\"heading 2\"/><w:basedOn w:val=\"Normal\"/>"
                + "<w:pPr><w:jc w:val=\"left\"/><w:spacing w:before=\"120\" w:after=\"120\" w:line=\"312\" w:lineRule=\"auto\"/><w:outlineLvl w:val=\"1\"/></w:pPr>"
                + rPrXml(28, true, false, "000000") + "</w:style>"
                + "<w:style w:type=\"paragraph\" w:styleId=\"Heading3\"><w:name w:val=\"heading 3\"/><w:basedOn w:val=\"Normal\"/>"
                + "<w:pPr><w:jc w:val=\"left\"/><w:spacing w:before=\"120\" w:after=\"120\" w:line=\"312\" w:lineRule=\"auto\"/><w:outlineLvl w:val=\"2\"/></w:pPr>"
                + rPrXml(28, true, true, "000000") + "</w:style>"
                + "<w:style w:type=\"paragraph\" w:styleId=\"Heading4\"><w:name w:val=\"heading 4\"/><w:basedOn w:val=\"Normal\"/>"
                + "<w:pPr><w:jc w:val=\"left\"/><w:spacing w:before=\"120\" w:after=\"120\" w:line=\"312\" w:lineRule=\"auto\"/><w:outlineLvl w:val=\"3\"/></w:pPr>"
                + rPrXml(28, false, true, "000000") + "</w:style>"
                + "<w:style w:type=\"paragraph\" w:styleId=\"Caption\"><w:name w:val=\"caption\"/><w:basedOn w:val=\"Normal\"/>"
                + "<w:pPr><w:jc w:val=\"center\"/><w:spacing w:before=\"60\" w:after=\"120\" w:line=\"312\" w:lineRule=\"auto\"/></w:pPr>"
                + rPrXml(26, false, true, "334155") + "</w:style>"
                + "<w:style w:type=\"paragraph\" w:styleId=\"CoverText\"><w:name w:val=\"CoverText\"/><w:basedOn w:val=\"Normal\"/></w:style>"
                + "</w:styles>";
    }

    private String buildDocumentXml() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\" "
                + "xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\" "
                + "xmlns:wp=\"http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing\" "
                + "xmlns:a=\"http://schemas.openxmlformats.org/drawingml/2006/main\" "
                + "xmlns:pic=\"http://schemas.openxmlformats.org/drawingml/2006/picture\">"
                + "<w:body>"
                + body
                + "<w:sectPr>"
                + "<w:footerReference w:type=\"default\" r:id=\"rIdFooter1\"/>"
                + "<w:pgSz w:w=\"11906\" w:h=\"16838\" w:orient=\"portrait\" w:code=\"9\"/>"
                + "<w:pgMar w:top=\"1134\" w:right=\"1134\" w:bottom=\"1701\" w:left=\"1701\" w:header=\"709\" w:footer=\"709\" w:gutter=\"0\"/>"
                + "<w:pgNumType w:start=\"1\"/>"
                + "</w:sectPr>"
                + "</w:body></w:document>";
    }

    private static String esc(String s) {
        if (s == null) return "";
        StringBuilder out = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '&') out.append("&amp;");
            else if (ch == '<') out.append("&lt;");
            else if (ch == '>') out.append("&gt;");
            else if (ch == '"') out.append("&quot;");
            else if (ch == '\'') out.append("&apos;");
            else if (ch >= 0x20 || ch == '\t' || ch == '\n' || ch == '\r') out.append(ch);
        }
        return out.toString();
    }
}
