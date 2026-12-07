package com.hrmgmt.tools;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.imageio.ImageIO;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Kiểm tra toàn vẹn cấu trúc OpenXML, hình ảnh, lề trang A4 (2-3-3-2 cm), Footer số trang,
 * font Times New Roman, 9 mục bắt buộc và từng đoạn văn trực tiếp trong w:body của báo cáo HUBT.
 */
public class AuditDeliverables {

    private static final String W_NS = "http://schemas.openxmlformats.org/wordprocessingml/2006/main";

    public static void main(String[] args) throws Exception {
        List<String> requiredFiles = List.of(
                "pom.xml",
                "README.md",
                ".gitignore",
                "run_app.bat",
                "init_db.bat",
                "restart_sql_and_run.bat",
                "sql/database.sql",
                "target/hr-management-1.0.0-all.jar",
                "docs/images/hubt_logo.png",
                "docs/1_Thiet_Ke_CSDL_Quan_Ly_Nhan_Su.docx",
                "docs/2_Bao_Cao_Do_An_Java_Quan_Ly_Nhan_Su.docx",
                "docs/3_Cau_Hoi_Bao_Ve_Do_An.md"
        );
        for (String rel : requiredFiles) {
            Path p = Path.of(rel);
            if (!Files.exists(p) || Files.size(p) == 0) {
                throw new AssertionError("Thiếu hoặc file rỗng: " + p.toAbsolutePath());
            }
        }

        auditDocx(Path.of("docs/1_Thiet_Ke_CSDL_Quan_Ly_Nhan_Su.docx"), 2, false);
        auditDocx(Path.of("docs/2_Bao_Cao_Do_An_Java_Quan_Ly_Nhan_Su.docx"), 12, true);

        System.out.println("AUDIT_DOCX_AND_FILES_OK");
    }

    private static void auditDocx(Path docxPath, int expectedImageCount, boolean isFinalReport) throws Exception {
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setNamespaceAware(true);
        DocumentBuilder db = dbf.newDocumentBuilder();

        int xmlCount = 0;
        int pngCount = 0;
        Set<String> entryNames = new HashSet<>();
        String docXml = "";
        String stylesXml = "";
        String appXml = "";
        String footerXml = "";
        Document docDom = null;

        try (ZipFile zip = new ZipFile(docxPath.toFile())) {
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                String name = entry.getName();
                entryNames.add(name);
                if (name.endsWith(".xml") || name.endsWith(".rels")) {
                    byte[] bytes;
                    try (InputStream in = zip.getInputStream(entry)) {
                        bytes = in.readAllBytes();
                    }
                    Document parsed;
                    try (InputStream in = new ByteArrayInputStream(bytes)) {
                        parsed = db.parse(in);
                    }
                    String text = new String(bytes, StandardCharsets.UTF_8);
                    if ("word/document.xml".equals(name)) {
                        docXml = text;
                        docDom = parsed;
                    }
                    if ("word/styles.xml".equals(name)) stylesXml = text;
                    if ("docProps/app.xml".equals(name)) appXml = text;
                    if ("word/footer1.xml".equals(name)) footerXml = text;
                    xmlCount++;
                } else if (name.startsWith("word/media/") && name.endsWith(".png")) {
                    try (InputStream in = zip.getInputStream(entry)) {
                        BufferedImage img = ImageIO.read(in);
                        if (img == null || img.getWidth() <= 200 || img.getHeight() <= 120) {
                            throw new AssertionError("Ảnh PNG nhúng không hợp lệ trong " + docxPath + ": " + name);
                        }
                    }
                    pngCount++;
                }
            }
        }

        for (String reqPart : List.of(
                "[Content_Types].xml", "_rels/.rels", "docProps/core.xml", "docProps/app.xml",
                "word/document.xml", "word/styles.xml", "word/settings.xml", "word/fontTable.xml",
                "word/footer1.xml", "word/_rels/document.xml.rels")) {
            if (!entryNames.contains(reqPart)) {
                throw new AssertionError(docxPath + " thiếu phần OpenXML: " + reqPart);
            }
        }

        for (String expected : List.of(
                "Chu Hoàng Hiếu",
                "3025129703",
                "TH30.18",
                "Lê Huy",
                "<a:graphic xmlns:a=\"http://schemas.openxmlformats.org/drawingml/2006/main\">",
                "<pic:pic xmlns:pic=\"http://schemas.openxmlformats.org/drawingml/2006/picture\">",
                "w:pgSz w:w=\"11906\" w:h=\"16838\"",
                "w:pgMar w:top=\"1134\" w:right=\"1134\" w:bottom=\"1701\" w:left=\"1701\"",
                "w:footerReference w:type=\"default\" r:id=\"rIdFooter1\"")) {
            if (!docXml.contains(expected)) {
                throw new AssertionError(docxPath + " thiếu thẻ/thông tin bắt buộc: " + expected);
            }
        }

        if (!footerXml.contains("PAGE")) {
            throw new AssertionError(docxPath + " thiếu trường đánh số trang PAGE trong footer1.xml");
        }
        if (docXml.contains("Consolas") || stylesXml.contains("Consolas")) {
            throw new AssertionError(docxPath + " vẫn còn font ngoài Times New Roman");
        }
        if (pngCount != expectedImageCount) {
            throw new AssertionError(docxPath + " kỳ vọng " + expectedImageCount + " ảnh PNG nhưng thấy " + pngCount);
        }

        int appPages = extractPagesCount(appXml);
        int checkedBodyParas = 0;
        if (isFinalReport) {
            if (appPages < 20) {
                throw new AssertionError(docxPath + " số trang < 20 (" + appPages + ")");
            }
            for (String section : List.of(
                    "MỤC LỤC",
                    "LỜI CẢM ƠN",
                    "DANH MỤC TỪ VIẾT TẮT",
                    "MỞ ĐẦU BÁO CÁO",
                    "CHƯƠNG 1. TỔNG QUAN VỀ PHẦN MỀM JAVA",
                    "CHƯƠNG 2. PHÂN TÍCH VÀ THIẾT KẾ",
                    "CHƯƠNG 3. PHẦN MỀM THỬ NGHIỆM",
                    "KẾT LUẬN ĐỀ TÀI",
                    "TÀI LIỆU THAM KHẢO")) {
                if (!docXml.contains(section)) {
                    throw new AssertionError(docxPath + " thiếu mục bắt buộc: " + section);
                }
            }
            for (String styleId : List.of("Heading1", "Heading2", "Heading3", "Heading4", "Normal")) {
                if (!docXml.contains("w:pStyle w:val=\"" + styleId + "\"")
                        || !stylesXml.contains("w:styleId=\"" + styleId + "\"")) {
                    throw new AssertionError(docxPath + " thiếu định nghĩa hoặc sử dụng style: " + styleId);
                }
            }
            checkedBodyParas = auditBodyParagraphs(docDom);
        }

        System.out.println("[AUDIT PASS] " + docxPath.getFileName()
                + " | XML/rels: " + xmlCount
                + " | PNG: " + pngCount
                + " | Pages(app.xml): " + appPages
                + " | BodyParas: " + checkedBodyParas
                + " | Size: " + Files.size(docxPath) + " bytes");
    }

    /** Kiểm tra 100% các thẻ w:p con trực tiếp của w:body đều tuân thủ đúng 5 quy chuẩn đoạn văn HUBT. */
    private static int auditBodyParagraphs(Document docDom) {
        Element body = (Element) docDom.getElementsByTagNameNS(W_NS, "body").item(0);
        NodeList children = body.getChildNodes();
        int count = 0;

        for (int i = 0; i < children.getLength(); i++) {
            Node node = children.item(i);
            if (!(node instanceof Element p) || !"p".equals(p.getLocalName())) {
                continue;
            }
            count++;
            Element pPr = firstChild(p, "pPr");
            if (pPr == null) {
                throw new AssertionError("Đoạn văn thiếu w:pPr tại vị trí #" + count);
            }
            Element pStyleEl = firstChild(pPr, "pStyle");
            String style = pStyleEl != null ? pStyleEl.getAttributeNS(W_NS, "val") : "";
            Element jcEl = firstChild(pPr, "jc");
            String jc = jcEl != null ? jcEl.getAttributeNS(W_NS, "val") : "";
            Element spacingEl = firstChild(pPr, "spacing");
            String before = spacingEl != null ? spacingEl.getAttributeNS(W_NS, "before") : "";
            String after = spacingEl != null ? spacingEl.getAttributeNS(W_NS, "after") : "";
            String line = spacingEl != null ? spacingEl.getAttributeNS(W_NS, "line") : "";
            String lineRule = spacingEl != null ? spacingEl.getAttributeNS(W_NS, "lineRule") : "";

            if (!"120".equals(before) || !"120".equals(after) || !"312".equals(line) || !"auto".equals(lineRule)) {
                throw new AssertionError("Sai spacing tại đoạn #" + count + " (style=" + style + "): "
                        + before + "/" + after + "/" + line + "/" + lineRule);
            }

            Element pRPr = firstChild(pPr, "rPr");
            if (pRPr == null) {
                throw new AssertionError("Đoạn văn thiếu w:pPr/w:rPr tại đoạn #" + count);
            }

            String text = extractText(p).trim();
            Element firstRun = firstChild(p, "r");
            Element rRPr = firstRun != null ? firstChild(firstRun, "rPr") : pRPr;
            assertRPrMatches(pRPr, rRPr, style, jc, text, count);
        }
        return count;
    }

    private static void assertRPrMatches(Element pRPr, Element rRPr, String style, String jc, String text, int idx) {
        String sz = childAttr(rRPr, "sz", "val");
        boolean bold = firstChild(rRPr, "b") != null;
        boolean italic = firstChild(rRPr, "i") != null;
        String pSz = childAttr(pRPr, "sz", "val");

        if (!sz.equals(pSz)) {
            throw new AssertionError("Lệch cỡ chữ pPr/rPr tại đoạn #" + idx + ": " + pSz + " vs " + sz);
        }

        switch (style) {
            case "Heading1" -> {
                if (!"center".equals(jc) || !"28".equals(sz) || !bold || italic) {
                    throw new AssertionError("Heading1 sai chuẩn tại #" + idx + " (" + text + ")");
                }
            }
            case "Heading2" -> {
                if (!text.matches("^\\d+\\.\\d+\\..*") || !"left".equals(jc) || !"28".equals(sz) || !bold || italic) {
                    throw new AssertionError("Heading2 sai chuẩn tại #" + idx + " (" + text + ")");
                }
            }
            case "Heading3" -> {
                if (!text.matches("^\\d+\\.\\d+\\.\\d+\\..*") || !"left".equals(jc) || !"28".equals(sz) || !bold || !italic) {
                    throw new AssertionError("Heading3 sai chuẩn tại #" + idx + " (" + text + ")");
                }
            }
            case "Heading4" -> {
                if (!text.matches("^\\d+\\.\\d+\\.\\d+\\.\\d+\\..*") || !"left".equals(jc) || !"28".equals(sz) || bold || !italic) {
                    throw new AssertionError("Heading4 sai chuẩn tại #" + idx + " (" + text + ")");
                }
            }
            case "Normal" -> {
                if (!"both".equals(jc) || !"26".equals(sz) || bold || italic) {
                    throw new AssertionError("Body text (Normal) sai chuẩn tại #" + idx + " (" + text + ")");
                }
            }
            default -> throw new AssertionError("Style không hợp lệ trong w:body/w:p tại #" + idx + ": " + style);
        }
    }

    private static Element firstChild(Element parent, String localName) {
        NodeList nl = parent.getChildNodes();
        for (int i = 0; i < nl.getLength(); i++) {
            Node n = nl.item(i);
            if (n instanceof Element el && localName.equals(el.getLocalName())) {
                return el;
            }
        }
        return null;
    }

    private static String childAttr(Element parent, String childLocal, String attrLocal) {
        Element c = firstChild(parent, childLocal);
        return c != null ? c.getAttributeNS(W_NS, attrLocal) : "";
    }

    private static String extractText(Element p) {
        StringBuilder sb = new StringBuilder();
        NodeList ts = p.getElementsByTagNameNS(W_NS, "t");
        for (int i = 0; i < ts.getLength(); i++) {
            sb.append(ts.item(i).getTextContent());
        }
        return sb.toString();
    }

    private static int extractPagesCount(String appXml) {
        Matcher m = Pattern.compile("<Pages>(\\d+)</Pages>").matcher(appXml);
        if (m.find()) {
            return Integer.parseInt(m.group(1));
        }
        return 0;
    }
}
