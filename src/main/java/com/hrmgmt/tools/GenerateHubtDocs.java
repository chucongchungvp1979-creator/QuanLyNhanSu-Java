package com.hrmgmt.tools;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Tạo 2 quyển tài liệu Word (.docx) chuẩn nộp LMS Khoa CNTT - HUBT:
 * 1) docs/1_Thiet_Ke_CSDL_Quan_Ly_Nhan_Su.docx
 * 2) docs/2_Bao_Cao_Do_An_Java_Quan_Ly_Nhan_Su.docx (đầy đủ 9 mục bắt buộc, >= 22 trang,
 *    đủ Heading cấp 1-4, Footer số trang, khổ A4 lề 2-3-3-2 cm, font Times New Roman).
 */
public class GenerateHubtDocs {

    private static final String UNI = "TRƯỜNG ĐẠI HỌC KINH DOANH VÀ CÔNG NGHỆ HÀ NỘI";
    private static final String FACULTY = "KHOA CÔNG NGHỆ THÔNG TIN";

    public static void main(String[] args) throws IOException {
        Path docsDir = Path.of("docs");
        Path imgDir = docsDir.resolve("images");
        Files.createDirectories(imgDir);

        if (!Files.exists(imgDir.resolve("erd_diagram.png"))) {
            DiagramGenerator.generateAll(imgDir);
        }

        Path logoPng = imgDir.resolve("hubt_logo.png");
        if (!Files.exists(logoPng)) {
            throw new IOException("Không tìm thấy logo HUBT tại: " + logoPng.toAbsolutePath());
        }

        buildDatabaseDesignDoc(docsDir.resolve("1_Thiet_Ke_CSDL_Quan_Ly_Nhan_Su.docx"), imgDir, logoPng);
        buildFinalReportDoc(docsDir.resolve("2_Bao_Cao_Do_An_Java_Quan_Ly_Nhan_Su.docx"), imgDir, logoPng);
    }

    private static void buildDatabaseDesignDoc(Path outFile, Path imgDir, Path logoPng) throws IOException {
        DocxBuilder doc = new DocxBuilder();
        doc.setDocTitle("Tài liệu Thiết kế Cơ sở dữ liệu - Phần mềm Quản lý Nhân sự");
        doc.addCoverPage(
                logoPng,
                UNI,
                FACULTY,
                "ĐỒ ÁN PHẦN MỀM JAVA",
                "TÀI LIỆU THIẾT KẾ CƠ SỞ DỮ LIỆU",
                "PHẦN MỀM QUẢN LÝ NHÂN SỰ\n(SỬ DỤNG JAVA SWING & MICROSOFT SQL SERVER)",
                "Sinh viên thực hiện : Chu Hoàng Hiếu\n"
                + "Mã sinh viên        : 3025129703\n"
                + "Lớp                 : TH30.18\n"
                + "Giảng viên hướng dẫn: Lê Huy\n"
                + "Hệ quản trị CSDL    : Microsoft SQL Server 2022 (Database: HRManagement)");

        doc.addChapterTitle("PHẦN 1. TỔNG QUAN CƠ SỞ DỮ LIỆU");
        doc.addParagraph("Cơ sở dữ liệu HRManagement được thiết kế trên hệ quản trị Microsoft SQL Server 2022 nhằm lưu trữ đồng bộ toàn bộ dữ liệu nghiệp vụ của Phần mềm Quản lý Nhân sự. Thiết kế tuân thủ các dạng chuẩn quan hệ (1NF, 2NF, 3NF), sử dụng kiểu chuỗi Unicode NVARCHAR cho dữ liệu tiếng Việt có dấu và thiết lập đầy đủ khóa chính, khóa ngoại cùng các ràng buộc toàn vẹn dữ liệu.");

        doc.addHeading2("1.1. Danh sách các bảng và khung nhìn (Views)");
        doc.addTable(
                new String[]{"STT", "Tên đối tượng", "Loại", "Vai trò trong hệ thống"},
                List.of(
                        new String[]{"1", "dbo.users", "Bảng", "Lưu tài khoản đăng nhập (ADMIN, HR) và trạng thái kích hoạt."},
                        new String[]{"2", "dbo.departments", "Bảng", "Lưu danh mục Phòng ban (mã PB, tên PB, SĐT, mô tả)."},
                        new String[]{"3", "dbo.positions", "Bảng", "Lưu danh mục Chức vụ kèm lương cơ bản và phụ cấp chuẩn."},
                        new String[]{"4", "dbo.employees", "Bảng", "Lưu hồ sơ nhân sự chi tiết, liên kết tới Phòng ban và Chức vụ."},
                        new String[]{"5", "dbo.salaries", "Bảng", "Lưu dữ liệu chấm công, tăng ca, thưởng, khấu trừ và lương thực lĩnh."},
                        new String[]{"6", "dbo.vw_employee_detail", "View", "Kết nối employees + departments + positions phục vụ tìm kiếm/lọc nhanh."},
                        new String[]{"7", "dbo.vw_payroll_detail", "View", "Kết nối salaries + employees + departments + positions hiển thị bảng lương."}
                ),
                new int[]{700, 2300, 1000, 5071}
        );

        doc.addHeading2("1.2. Phân tích mối quan hệ giữa các thực thể");
        doc.addBullet("Quan hệ departments (1) - (N) employees: ", "Mỗi phòng ban có nhiều nhân viên; mỗi nhân viên thuộc đúng một phòng ban. Ràng buộc ON DELETE NO ACTION ngăn chặn xóa phòng ban khi vẫn còn nhân viên trực thuộc.");
        doc.addBullet("Quan hệ positions (1) - (N) employees: ", "Mỗi chức vụ có thể áp dụng cho nhiều nhân viên; mỗi nhân viên giữ một chức vụ chính. Ràng buộc ON DELETE NO ACTION bảo vệ danh mục chức vụ đang được sử dụng.");
        doc.addBullet("Quan hệ employees (1) - (N) salaries: ", "Mỗi nhân viên có nhiều kỳ bảng lương theo từng tháng và năm. Khóa duy nhất UQ_salaries_emp_period(emp_id, month, year) đảm bảo mỗi nhân viên chỉ có một bảng lương trong cùng một kỳ.");

        doc.addChapterTitle("PHẦN 2. SƠ ĐỒ QUAN HỆ CƠ SỞ DỮ LIỆU (ERD)");
        doc.addImage(imgDir.resolve("erd_diagram.png"), "Hình 1. Sơ đồ liên kết thực thể (ERD) cơ sở dữ liệu HRManagement");

        doc.addChapterTitle("PHẦN 3. ĐẶC TẢ CHI TIẾT CÁC BẢNG DỮ LIỆU");
        addDataDictionaryTables(doc, false);

        doc.addChapterTitle("PHẦN 4. MÃ LỆNH SQL KHỞI TẠO CƠ SỞ DỮ LIỆU");
        doc.addParagraph("Toàn bộ mã lệnh T-SQL khởi tạo bảng, View và dữ liệu mẫu được lưu tại file sql/database.sql trong mã nguồn dự án:");
        String sqlContent = Files.readString(Path.of("sql/database.sql"), StandardCharsets.UTF_8);
        doc.addCodeBlock(sqlContent);

        doc.writeTo(outFile);
        System.out.println("Đã xuất " + outFile.getFileName() + " (ước lượng " + doc.getEstimatedPageCount() + " trang)");
    }

    private static void buildFinalReportDoc(Path outFile, Path imgDir, Path logoPng) throws IOException {
        DocxBuilder doc = new DocxBuilder();
        doc.setDocTitle("Báo cáo Đồ án Phần mềm Java - Xây dựng Phần mềm Quản lý Nhân sự");

        // 1. TRANG BÌA
        doc.addCoverPage(
                logoPng,
                UNI,
                FACULTY,
                "ĐỒ ÁN PHẦN MỀM JAVA",
                "BÁO CÁO ĐỒ ÁN MÔN HỌC",
                "XÂY DỰNG PHẦN MỀM QUẢN LÝ NHÂN SỰ\nBẰNG NGÔN NGỮ JAVA VÀ SQL SERVER",
                "Sinh viên thực hiện : Chu Hoàng Hiếu\n"
                + "Mã sinh viên        : 3025129703\n"
                + "Lớp                 : TH30.18\n"
                + "Giảng viên hướng dẫn: Lê Huy\n"
                + "Link GitHub mã nguồn: https://github.com/hieu3025129703/QuanLyNhanSu-Java");

        // 2. MỤC LỤC
        doc.addChapterTitle("MỤC LỤC");
        doc.addParagraph("Bảng dưới đây liệt kê toàn bộ cấu trúc các phần, chương và tiểu mục chính được trình bày trong quyển báo cáo đồ án phần mềm Java.");
        doc.addTable(
                new String[]{"Mục / Chương", "Nội dung trình bày"},
                List.of(
                        new String[]{"MỤC LỤC", "Tổng hợp cấu trúc nội dung báo cáo đồ án"},
                        new String[]{"LỜI CẢM ƠN", "Lời tri ân gửi tới Nhà trường, Khoa CNTT và Giảng viên hướng dẫn"},
                        new String[]{"DANH MỤC TỪ VIẾT TẮT", "Giải nghĩa các thuật ngữ chuyên ngành và từ viết tắt"},
                        new String[]{"MỞ ĐẦU BÁO CÁO", "Lý do chọn đề tài, mục tiêu, phạm vi và phương pháp thực hiện"},
                        new String[]{"CHƯƠNG 1", "TỔNG QUAN VỀ PHẦN MỀM JAVA"},
                        new String[]{"  1.1", "Tổng quan về ngôn ngữ lập trình Java và phương pháp hướng đối tượng"},
                        new String[]{"  1.2", "Công nghệ phát triển giao diện người dùng với Java Swing và FlatLaf"},
                        new String[]{"  1.3", "Công nghệ kết nối cơ sở dữ liệu Microsoft SQL Server qua JDBC"},
                        new String[]{"  1.4", "Tổng quan bài toán Quản lý Nhân sự tại doanh nghiệp"},
                        new String[]{"CHƯƠNG 2", "PHÂN TÍCH VÀ THIẾT KẾ"},
                        new String[]{"  2.1", "Phân tích yêu cầu hệ thống phần mềm"},
                        new String[]{"  2.2", "Mô hình hóa chức năng với biểu đồ BFD và Use Case"},
                        new String[]{"  2.3", "Thiết kế kiến trúc phân lớp và sơ đồ lớp hệ thống"},
                        new String[]{"  2.4", "Thiết kế cơ sở dữ liệu quan hệ trên Microsoft SQL Server"},
                        new String[]{"CHƯƠNG 3", "PHẦN MỀM THỬ NGHIỆM"},
                        new String[]{"  3.1", "Cài đặt môi trường và triển khai cơ sở dữ liệu thực nghiệm"},
                        new String[]{"  3.2", "Kết quả chạy thử nghiệm các Form chức năng của phần mềm"},
                        new String[]{"  3.3", "Kịch bản và kết quả kiểm thử phần mềm (Test Cases)"},
                        new String[]{"  3.4", "Đánh giá tổng thể chất lượng phần mềm sau thử nghiệm"},
                        new String[]{"KẾT LUẬN ĐỀ TÀI", "Kết quả đạt được, hạn chế và hướng phát triển tiếp theo"},
                        new String[]{"TÀI LIỆU THAM KHẢO", "Danh mục giáo trình và tài liệu kỹ thuật tham khảo"}
                ),
                new int[]{2300, 6771}
        );
        doc.addPageBreak();

        // 3. LỜI CẢM ƠN
        doc.addChapterTitle("LỜI CẢM ƠN");
        doc.addParagraph("Lời đầu tiên, em xin bày tỏ lòng biết ơn sâu sắc tới Ban Giám hiệu Trường Đại học Kinh doanh và Công nghệ Hà Nội cùng toàn thể quý thầy cô trong Khoa Công nghệ Thông tin đã tạo điều kiện thuận lợi về cơ sở vật chất, chương trình đào tạo bài bản và môi trường học tập chuyên nghiệp trong suốt thời gian qua.");
        doc.addParagraph("Đặc biệt, em xin gửi lời cảm ơn chân thành và sâu sắc nhất tới thầy Lê Huy – giảng viên trực tiếp hướng dẫn môn Đồ án phần mềm Java. Thầy đã tận tình chỉ bảo từ khâu định hướng đề tài, góp ý phương án phân tích thiết kế cơ sở dữ liệu, chuẩn hóa kiến trúc phân lớp cho đến quá trình hoàn thiện giao diện, kiểm thử ứng dụng và trình bày quyển báo cáo khoa học.");
        doc.addParagraph("Trong quá trình nghiên cứu và lập trình thực tế Phần mềm Quản lý Nhân sự bằng ngôn ngữ Java kết nối cơ sở dữ liệu Microsoft SQL Server, mặc dù đã rất cố gắng trau dồi kiến thức, tối ưu mã nguồn và kiểm thử kỹ lưỡng mọi nghiệp vụ, song đồ án khó tránh khỏi những thiếu sót nhất định về mặt chuyên môn cũng như kinh nghiệm triển khai thực tiễn. Em kính mong nhận được sự đóng góp, nhận xét quý báu của quý thầy cô để em tiếp tục hoàn thiện kiến thức và nâng cấp phần mềm tốt hơn trong tương lai.");
        doc.addParagraph("Em xin kính chúc quý thầy cô luôn dồi dào sức khỏe, nhiệt huyết và đạt được nhiều thành công hơn nữa trong sự nghiệp trồng người.");
        doc.addPageBreak();

        // 4. DANH MỤC TỪ VIẾT TẮT
        doc.addChapterTitle("DANH MỤC TỪ VIẾT TẮT");
        doc.addParagraph("Để thuận tiện cho việc theo dõi các thuật ngữ chuyên ngành được sử dụng xuyên suốt trong nội dung phân tích, thiết kế và cài đặt mã nguồn của đồ án, bảng dưới đây tổng hợp đầy đủ các từ viết tắt phổ biến:");
        doc.addTable(
                new String[]{"Từ viết tắt", "Thuật ngữ đầy đủ tiếng Anh", "Ý nghĩa tiếng Việt"},
                List.of(
                        new String[]{"API", "Application Programming Interface", "Giao diện lập trình ứng dụng"},
                        new String[]{"BFD", "Business Function Diagram", "Biểu đồ phân rã chức năng nghiệp vụ"},
                        new String[]{"BOM", "Byte Order Mark", "Dấu thứ tự byte nhận diện mã hóa UTF-8"},
                        new String[]{"CRUD", "Create, Read, Update, Delete", "Các thao tác Thêm, Đọc, Sửa, Xóa dữ liệu"},
                        new String[]{"CSDL", "Cơ sở dữ liệu (Database)", "Hệ thống lưu trữ dữ liệu có cấu trúc"},
                        new String[]{"CSV", "Comma-Separated Values", "Định dạng tệp văn bản phân cách bằng dấu phẩy"},
                        new String[]{"DAO", "Data Access Object", "Đối tượng truy cập và thao tác cơ sở dữ liệu"},
                        new String[]{"DBMS", "Database Management System", "Hệ quản trị cơ sở dữ liệu"},
                        new String[]{"ERD", "Entity Relationship Diagram", "Biểu đồ liên kết thực thể"},
                        new String[]{"FK", "Foreign Key", "Khóa ngoại liên kết giữa các bảng dữ liệu"},
                        new String[]{"GUI", "Graphical User Interface", "Giao diện người dùng đồ họa"},
                        new String[]{"HUBT", "Hanoi University of Business and Technology", "Trường Đại học Kinh doanh và Công nghệ Hà Nội"},
                        new String[]{"JDBC", "Java Database Connectivity", "Chuẩn kết nối cơ sở dữ liệu của ngôn ngữ Java"},
                        new String[]{"JDK / JVM", "Java Development Kit / Java Virtual Machine", "Bộ công cụ phát triển và Máy ảo Java"},
                        new String[]{"OOP", "Object-Oriented Programming", "Lập trình hướng đối tượng"},
                        new String[]{"PK", "Primary Key", "Khóa chính định danh duy nhất bản ghi"}
                ),
                new int[]{1600, 3600, 3871}
        );
        doc.addPageBreak();

        // 5. MỞ ĐẦU BÁO CÁO
        doc.addChapterTitle("MỞ ĐẦU BÁO CÁO");
        doc.addParagraph("Lý do chọn đề tài: Trong mọi doanh nghiệp hiện đại, nguồn nhân lực luôn là tài sản cốt lõi quyết định năng lực cạnh tranh và hiệu quả vận hành của tổ chức. Công tác quản lý nhân sự bao gồm nhiều nghiệp vụ liên kết chặt chẽ với nhau như theo dõi cơ cấu phòng ban, phân công chức vụ, quản lý hồ sơ thông tin cá nhân, kiểm soát ngày công làm việc, giờ tăng ca và tính toán bảng lương hàng tháng.");
        doc.addParagraph("Thực tế tại nhiều đơn vị quy mô vừa và nhỏ cho thấy việc lưu trữ hồ sơ nhân viên và tính lương thủ công trên nhiều tệp bảng tính rời rạc thường dẫn đến tình trạng phân tán dữ liệu, khó kiểm soát lịch sử điều chuyển, dễ phát sinh sai sót trong công thức tính tiền công hoặc khấu trừ và tốn nhiều thời gian tổng hợp báo cáo thống kê cho ban lãnh đạo. Việc xây dựng một phần mềm Quản lý Nhân sự chuyên biệt, kết nối tập trung với hệ quản trị cơ sở dữ liệu quan hệ là yêu cầu cấp thiết mang lại tính chính xác, bảo mật và kịp thời.");
        doc.addParagraph("Mục tiêu và phạm vi nghiên cứu: Đồ án tập trung xây dựng hoàn chỉnh ứng dụng desktop \"Phần mềm Quản lý Nhân sự\" trên nền tảng ngôn ngữ lập trình Java 17 và hệ quản trị cơ sở dữ liệu Microsoft SQL Server 2022 với các mục tiêu trọng tâm:");
        doc.addBullet("Xây dựng cơ sở dữ liệu chuẩn hóa: ", "Thiết kế 5 bảng dữ liệu có khóa chính, khóa ngoại, ràng buộc kiểm tra và 2 khung nhìn tổng hợp phục vụ truy vấn nhanh và bảo toàn toàn vẹn dữ liệu tiếng Việt Unicode.");
        doc.addBullet("Xây dựng giao diện trực quan hiện đại: ", "Thiết kế 05 Form và màn hình chức năng bằng Java Swing kết hợp thư viện FlatLaf 3.5.4, hỗ trợ đầy đủ thao tác Thêm, Sửa, Xóa, Tìm kiếm, Lọc, Sắp xếp và Xuất dữ liệu ra tệp CSV tương thích Microsoft Excel.");
        doc.addBullet("Áp dụng mô hình kiến trúc chuẩn: ", "Phân tách mã nguồn thành 3 tầng rõ ràng UI - Service - DAO giúp dễ dàng bảo trì, mở rộng và kiểm thử độc lập các quy tắc nghiệp vụ.");
        doc.addParagraph("Phương pháp thực hiện và bố cục báo cáo: Đề tài được triển khai theo quy trình phát triển phần mềm từng bước gồm khảo sát bài toán thực tế, mô hình hóa yêu cầu nghiệp vụ, thiết kế cơ sở dữ liệu quan hệ, cài đặt các tầng xử lý bằng công cụ Apache Maven và kiểm thử tự động kết hợp kiểm thử giao diện trực tiếp trên dữ liệu thực.");
        doc.addParagraph("Ngoài các phần mở đầu và kết luận, nội dung chính của báo cáo được chia thành 3 chương:");
        doc.addBullet("Chương 1 - Tổng quan về phần mềm Java: ", "Trình bày nền tảng công nghệ Java, lập trình hướng đối tượng, giao diện Java Swing/FlatLaf, kết nối JDBC SQL Server và phân tích tổng quan bài toán quản lý nhân sự.");
        doc.addBullet("Chương 2 - Phân tích và thiết kế: ", "Trình bày chi tiết yêu cầu chức năng, phi chức năng, biểu đồ phân rã chức năng BFD, biểu đồ Use Case, kiến trúc phân lớp, sơ đồ lớp và đặc tả chi tiết 5 bảng dữ liệu trong SQL Server.");
        doc.addBullet("Chương 3 - Phần mềm thử nghiệm: ", "Hướng dẫn cài đặt môi trường, minh họa hình ảnh chạy thực tế tất cả các Form chức năng trên dữ liệu thật và tổng hợp bảng kịch bản kiểm thử nghiệm thu.");
        doc.addPageBreak();

        // 6. CHƯƠNG 1
        doc.addChapterTitle("CHƯƠNG 1. TỔNG QUAN VỀ PHẦN MỀM JAVA");

        doc.addHeading2("1.1. Tổng quan về ngôn ngữ lập trình Java và phương pháp hướng đối tượng");
        doc.addHeading3("1.1.1. Lịch sử phát triển và đặc trưng kiến trúc nền tảng Java");
        doc.addParagraph("Java là ngôn ngữ lập trình hướng đối tượng mạnh mẽ do Sun Microsystems giới thiệu lần đầu năm 1995 và hiện được tập đoàn Oracle phát triển cùng cộng đồng OpenJDK. Với nguyên lý cốt lõi \"Write Once, Run Anywhere\", mã nguồn Java được biên dịch thành mã trung gian độc lập phần cứng (bytecode) có khả năng thực thi ổn định trên bất kỳ hệ điều hành nào có cài đặt Máy ảo Java (JVM). Trong phạm vi đồ án này, hệ thống sử dụng phiên bản Java 17 LTS (Long-Term Support) nhằm tận dụng hiệu năng tối ưu, cú pháp hiện đại và tính ổn định lâu dài.");

        doc.addHeading4("1.1.1.1. Cơ chế biên dịch bytecode và Máy ảo Java (JVM)");
        doc.addParagraph("Khác với các ngôn ngữ biên dịch thẳng sang mã máy thuần túy cho từng bộ xử lý, trình biên dịch javac chuyển mã nguồn .java thành tập tin .class chứa tập lệnh bytecode chuẩn hóa. Khi người dùng khởi chạy phần mềm Quản lý Nhân sự, JVM tải các lớp bytecode cần thiết, thực hiện kiểm tra an toàn bộ nhớ rồi thông dịch kết hợp biên dịch tức thời (JIT Compiler) các đoạn mã thường xuyên chạy thành mã máy gốc, mang lại tốc độ xử lý nhanh và khả năng tương thích cao trên môi trường Windows 10/11.");

        doc.addHeading4("1.1.1.2. Cơ chế quản lý bộ nhớ tự động và thu gom rác (Garbage Collection)");
        doc.addParagraph("Một ưu thế quan trọng của Java khi xây dựng ứng dụng quản lý nhiều bảng biểu là cơ chế tự động cấp phát vùng nhớ Heap cho đối tượng và tự động thu hồi các vùng nhớ không còn tham chiếu thông qua bộ thu gom rác (Garbage Collector). Điều này giúp hạn chế tối đa các lỗi tràn bộ nhớ, rò rỉ con trỏ thường gặp và đảm bảo phần mềm hoạt động bền bỉ khi nhân viên nhân sự thao tác tra cứu liên tục trong nhiều giờ.");

        doc.addHeading3("1.1.2. Bốn nguyên lý lập trình hướng đối tượng áp dụng trong dự án");
        doc.addParagraph("Toàn bộ kiến trúc gói com.hrmgmt được thiết kế dựa trên bốn trụ cột của lập trình hướng đối tượng:");
        doc.addBullet("Tính đóng gói (Encapsulation): ", "Các lớp thực thể như User, Department, Position, Employee, SalaryRecord đặt thuộc tính ở phạm vi private và chỉ cho phép truy xuất thông qua các phương thức getter/setter nhằm bảo vệ trạng thái hợp lệ của dữ liệu.");
        doc.addBullet("Tính kế thừa (Inheritance): ", "Các cửa sổ và màn hình giao diện kế thừa từ javax.swing.JFrame và javax.swing.JPanel; các lớp ngoại lệ DuplicateKeyException, ForeignKeyConstraintException kế thừa java.sql.SQLException để chuẩn hóa xử lý lỗi từ SQL Server.");
        doc.addBullet("Tính đa hình (Polymorphism): ", "Giao diện Refreshable định nghĩa phương thức refreshData() được cài đặt bởi cả bốn màn hình DashboardPanel, DepartmentPositionPanel, EmployeePanel và SalaryPanel, giúp MainFrame đồng bộ làm mới dữ liệu khi chuyển tab hoặc nhấn phím F5.");
        doc.addBullet("Tính trừu tượng (Abstraction): ", "Tầng giao diện không trực tiếp viết câu lệnh SQL mà chỉ gọi các dịch vụ nghiệp vụ trừu tượng ở tầng Service như EmployeeService hay SalaryService.");

        doc.addHeading2("1.2. Công nghệ phát triển giao diện người dùng với Java Swing và FlatLaf");
        doc.addHeading3("1.2.1. Kiến trúc thành phần giao diện của thư viện Java Swing");
        doc.addParagraph("Java Swing thuộc thư viện Java Foundation Classes (JFC), cung cấp hệ thống thành phần đồ họa nhẹ (lightweight components) hoàn toàn viết bằng Java. Swing hỗ trợ mô hình thiết kế tách biệt giữa dữ liệu và hiển thị, tiêu biểu như DefaultTableModel kết hợp JTable để hiển thị danh sách nhân sự, bảng lương hàng tháng và JComboBox kết hợp đối tượng Department, Position để chọn nhanh danh mục mà vẫn giữ đúng khóa ngoại bên dưới.");
        doc.addParagraph("Trong phần mềm Quản lý Nhân sự, bố cục màn hình được kết hợp linh hoạt giữa BorderLayout (phân chia vùng nhập liệu, thanh tìm kiếm và bảng dữ liệu), GridBagLayout (căn thẳng hàng các cặp nhãn và ô nhập liệu nhiều cột) và GridLayout (chia đều thẻ KPI và chia đôi màn hình Phòng ban - Chức vụ).");

        doc.addHeading3("1.2.2. Hiện đại hóa trải nghiệm người dùng với thư viện FlatLaf 3.5.4");
        doc.addParagraph("Giao diện Swing mặc định thường mang kiểu dáng cũ và thiếu nhất quán trên các màn hình có độ phân giải cao. Để khắc phục nhược điểm này, đồ án tích hợp thư viện mã nguồn mở FlatLaf phiên bản 3.5.4 (Flat Light Look and Feel). FlatLaf cung cấp giao diện phẳng hiện đại, hỗ trợ bo tròn góc nút bấm, hiển thị văn bản gợi ý (placeholder text) bên trong ô nhập liệu, phân tách màu sắc theo ngữ nghĩa thao tác (xanh dương cho Thêm/Tìm, xanh lá cho Cập nhật, đỏ cho Xóa, cam cho Tính lương nhanh) và hiển thị sắc nét bộ chữ tiếng Việt Unicode UTF-8.");

        doc.addHeading2("1.3. Công nghệ kết nối cơ sở dữ liệu Microsoft SQL Server qua JDBC");
        doc.addHeading3("1.3.1. Kiến trúc trình điều khiển Microsoft JDBC Driver và quản lý kết nối");
        doc.addParagraph("JDBC (Java Database Connectivity) là giao diện chuẩn cho phép chương trình Java kết nối và trao đổi dữ liệu với các hệ quản trị cơ sở dữ liệu quan hệ. Đồ án sử dụng trình điều khiển loại 4 thuần Java của Microsoft là mssql-jdbc phiên bản 12.8.1.jre11.");
        doc.addParagraph("Lớp DatabaseConnection trong gói com.hrmgmt.config đọc thông số chuỗi kết nối, tài khoản và thời gian chờ từ tệp cấu hình db.properties mã hóa UTF-8. Cách tổ chức này cho phép thay đổi địa chỉ máy chủ SQL Server, tên cơ sở dữ liệu hoặc thông tin đăng nhập mà không cần biên dịch lại mã nguồn Java.");

        doc.addHeading3("1.3.2. Bảo mật truy vấn với PreparedStatement và quản lý tài nguyên tự động");
        doc.addParagraph("Toàn bộ truy vấn thêm, sửa, xóa và tìm kiếm tại tầng DAO đều sử dụng giao diện java.sql.PreparedStatement với các tham số dấu hỏi (?) thay vì ghép chuỗi trực tiếp vào lệnh SQL. Cơ chế truyền tham số giúp ngăn chặn triệt để lỗ hổng tấn công SQL Injection, đồng thời tự động hỗ trợ kiểu chuỗi Unicode NVARCHAR cho tiếng Việt có dấu.");
        doc.addParagraph("Bên cạnh đó, mọi đối tượng Connection, PreparedStatement và ResultSet đều được khởi tạo bên trong khối lệnh try-with-resources để hệ thống tự động giải phóng kết nối ngay sau khi truy vấn hoàn tất hoặc khi phát sinh ngoại lệ, tránh hiện tượng cạn kiệt kết nối trên máy chủ SQL Server.");

        doc.addHeading2("1.4. Tổng quan bài toán Quản lý Nhân sự tại doanh nghiệp");
        doc.addHeading3("1.4.1. Thực trạng công tác quản lý hồ sơ nhân sự và tính lương");
        doc.addParagraph("Tại các doanh nghiệp đang mở rộng quy mô, phòng Hành chính - Nhân sự phải thường xuyên xử lý các biến động như tuyển mới nhân viên, điều chuyển phòng ban, điều chỉnh chức vụ và tổng hợp ngày công, giờ làm thêm vào mỗi cuối tháng. Khi dữ liệu nằm rải rác ở nhiều bảng tính cá nhân, việc đối chiếu giữa mức lương cơ bản theo chức vụ với ngày công thực tế mất rất nhiều thời gian và dễ xảy ra sai lệch khi thay đổi thông số.");

        doc.addHeading3("1.4.2. Yêu cầu đặt ra đối với hệ thống phần mềm Quản lý Nhân sự");
        doc.addParagraph("Từ thực trạng trên, phần mềm Quản lý Nhân sự cần đáp ứng đồng bộ bốn bài toán cốt lõi: (1) Tập trung hóa dữ liệu phòng ban, chức vụ và hồ sơ nhân viên vào một cơ sở dữ liệu duy nhất trên SQL Server; (2) Tự động kiểm tra tính hợp lệ của thông tin đầu vào như độ tuổi lao động, số điện thoại, định dạng email và bảo vệ toàn vẹn tham chiếu giữa phòng ban, chức vụ với nhân viên; (3) Hỗ trợ tìm kiếm, lọc đa chiều nhanh chóng; (4) Tự động hóa phép tính lương thực lĩnh theo công thức minh bạch và cho phép xuất dữ liệu ra tệp CSV để phục vụ in ấn, lưu trữ.");
        doc.addPageBreak();

        // 7. CHƯƠNG 2
        doc.addChapterTitle("CHƯƠNG 2. PHÂN TÍCH VÀ THIẾT KẾ");

        doc.addHeading2("2.1. Phân tích yêu cầu hệ thống phần mềm");
        doc.addHeading3("2.1.1. Phân tích nhóm yêu cầu chức năng nghiệp vụ");
        doc.addHeading4("2.1.1.1. Nhóm chức năng quản trị danh mục và hồ sơ nhân sự");
        doc.addParagraph("Nhóm chức năng này đảm bảo khả năng quản lý xuyên suốt cơ cấu tổ chức và thông tin cá nhân của toàn bộ nhân viên trong doanh nghiệp:");
        doc.addBullet("Đăng nhập và kiểm tra kết nối: ", "Xác thực tài khoản người dùng (ADMIN hoặc HR) từ bảng dbo.users, hỗ trợ ẩn/hiện mật khẩu và kiểm tra trạng thái kết nối SQL Server trực tiếp trên màn hình đăng nhập.");
        doc.addBullet("Quản lý Phòng ban và Chức vụ: ", "Cho phép Thêm, Sửa, Xóa, Tìm kiếm thông tin phòng ban (mã PB, tên PB, SĐT, mô tả) và chức vụ (mã CV, tên CV, lương cơ bản, phụ cấp). Hiển thị tự động số nhân viên hiện có của từng đơn vị và chặn xóa khi vẫn còn nhân viên trực thuộc.");
        doc.addBullet("Quản lý Hồ sơ Nhân sự: ", "Thực hiện đầy đủ Thêm mới, Cập nhật, Xóa hồ sơ nhân viên gồm mã NV, họ tên, ngày sinh, giới tính, SĐT, email, địa chỉ, ngày vào làm, phòng ban, chức vụ và trạng thái làm việc. Hỗ trợ tìm kiếm theo từ khóa kết hợp lọc theo phòng ban, chức vụ, trạng thái và sắp xếp theo nhiều tiêu chí.");

        doc.addHeading4("2.1.1.2. Nhóm chức năng chấm công, tính lương và báo cáo thống kê");
        doc.addParagraph("Nhóm chức năng này phục vụ tổng hợp số liệu quản trị và tự động hóa công tác tính lương hàng tháng:");
        doc.addBullet("Chấm công và Tính lương tháng: ", "Ghi nhận số ngày công chuẩn (0 đến 31 ngày), số giờ tăng ca, tiền thưởng và khấu trừ theo từng nhân viên và kỳ lương (tháng/năm). Tự động nạp lương cơ bản và phụ cấp theo chức vụ hiện tại và hiển thị kết quả Thực lĩnh dự kiến tức thời ngay khi người dùng nhập liệu.");
        doc.addBullet("Tính lương nhanh cả tháng: ", "Cho phép tạo tự động hàng loạt bản ghi bảng lương mặc định 26 ngày công cho toàn bộ nhân viên đang làm việc chưa có bảng lương trong kỳ đã chọn chỉ bằng một thao tác xác nhận.");
        doc.addBullet("Tổng quan và Xuất báo cáo: ", "Cung cấp màn hình Dashboard hiển thị 4 thẻ KPI tổng hợp kèm biểu đồ phân bố nhân sự theo phòng ban; hỗ trợ xuất danh sách nhân viên và bảng lương ra tệp CSV chuẩn UTF-8 BOM mở tiếng Việt chính xác trên Microsoft Excel.");

        doc.addHeading3("2.1.2. Phân tích nhóm yêu cầu phi chức năng và ràng buộc kỹ thuật");
        doc.addParagraph("Hệ thống được thiết kế đáp ứng các tiêu chí kỹ thuật chặt chẽ gồm: sử dụng hoàn toàn giao diện tiếng Việt có dấu UTF-8; phản hồi thao tác truy vấn dưới 1 giây với dữ liệu doanh nghiệp vừa và nhỏ; kiểm tra đầy đủ ràng buộc nghiệp vụ tại tầng Service (nhân viên đủ 18 tuổi trở lên, ngày vào làm sau ngày sinh ít nhất 18 năm, số điện thoại gồm 10 chữ số bắt đầu bằng số 0, email hợp lệ, tiền tệ sử dụng BigDecimal chính xác tuyệt đối); đóng gói thành tệp JAR độc lập chạy trực tiếp trên JDK 17.");

        doc.addHeading2("2.2. Mô hình hóa chức năng với biểu đồ BFD và Use Case");
        doc.addHeading3("2.2.1. Biểu đồ phân rã chức năng hệ thống (BFD)");
        doc.addParagraph("Biểu đồ phân rã chức năng (Business Function Diagram) mô tả cấu trúc phân cấp các nhóm chức năng chính của Phần mềm Quản lý Nhân sự từ cấp tổng quát đến từng tác vụ chi tiết ở các màn hình:");
        doc.addImage(imgDir.resolve("bfd_diagram.png"), "Hình 2.1. Biểu đồ phân rã chức năng (BFD) của Phần mềm Quản lý Nhân sự");

        doc.addHeading3("2.2.2. Biểu đồ Use Case tổng quát và đặc tả chi tiết các ca sử dụng");
        doc.addParagraph("Hệ thống phục vụ hai nhóm tác nhân chính là Quản trị viên hệ thống (ADMIN - có toàn quyền quản trị danh mục tổ chức, hồ sơ nhân sự và bảng lương) và Chuyên viên Nhân sự (HR - vận hành hồ sơ nhân sự, chấm công, tính lương và xuất báo cáo).");
        doc.addImage(imgDir.resolve("usecase_diagram.png"), "Hình 2.2. Biểu đồ Use Case tổng quát của Phần mềm Quản lý Nhân sự");
        doc.addParagraph("Bảng dưới đây đặc tả chi tiết luồng xử lý và ngoại lệ của các ca sử dụng trọng tâm trong hệ thống:");
        doc.addTable(
                new String[]{"Mã UC", "Tên Use Case", "Tác nhân", "Luồng xử lý chính và ngoại lệ"},
                List.of(
                        new String[]{"UC01", "Đăng nhập hệ thống", "ADMIN, HR", "Nhập tên đăng nhập và mật khẩu; hệ thống kiểm tra trên dbo.users. Nếu sai tài khoản hoặc mất kết nối SQL sẽ hiển thị cảnh báo rõ nguyên nhân."},
                        new String[]{"UC02", "Quản lý Phòng ban & Chức vụ", "ADMIN", "Xem danh sách, tìm kiếm theo từ khóa, thêm mới, chỉnh sửa hoặc xóa phòng ban/chức vụ. Nếu xóa đơn vị còn nhân viên sẽ báo lỗi khóa ngoại và giữ nguyên dữ liệu."},
                        new String[]{"UC03", "Quản lý Hồ sơ Nhân sự", "ADMIN, HR", "Nhập hồ sơ nhân viên, kiểm tra ngày sinh (>=18 tuổi), SĐT, email, mã duy nhất. Cho phép lọc theo phòng ban/chức vụ/trạng thái, sắp xếp và xuất danh sách CSV."},
                        new String[]{"UC04", "Chấm công & Tính lương", "ADMIN, HR", "Chọn nhân viên và kỳ tháng/năm; nhập ngày công, tăng ca, thưởng, khấu trừ. Hệ thống tính Thực lĩnh tự động, hỗ trợ Tính lương nhanh cả tháng và xuất CSV."}
                ),
                new int[]{950, 2050, 1300, 4771}
        );

        doc.addHeading2("2.3. Thiết kế kiến trúc phân lớp và sơ đồ lớp hệ thống");
        doc.addHeading3("2.3.1. Thiết kế kiến trúc 3 tầng (UI - Service - DAO)");
        doc.addParagraph("Để tránh việc trộn lẫn mã giao diện Swing với câu lệnh SQL khó bảo trì, phần mềm áp dụng nghiêm ngặt kiến trúc 3 tầng phân tách trách nhiệm rõ ràng từ tầng giao diện người dùng (UI) xuống tầng xử lý nghiệp vụ (Service), tầng truy cập dữ liệu (DAO) và cuối cùng là cơ sở dữ liệu SQL Server.");
        doc.addImage(imgDir.resolve("architecture_diagram.png"), "Hình 2.3. Kiến trúc phân lớp 3-Layer kết nối SQL Server của hệ thống");

        doc.addHeading3("2.3.2. Thiết kế sơ đồ lớp chi tiết (Class Diagram)");
        doc.addParagraph("Mã nguồn được tổ chức khoa học trong gói gốc com.hrmgmt với 6 gói con chuyên biệt. Sơ đồ lớp dưới đây thể hiện mối quan hệ phụ thuộc và các phương thức trọng yếu giữa các lớp thực thể, DAO, Service và UI:");
        doc.addImage(imgDir.resolve("class_diagram.png"), "Hình 2.4. Sơ đồ lớp chính (Class Diagram) trong gói com.hrmgmt");
        doc.addTable(
                new String[]{"Gói (Package)", "Các lớp tiêu biểu", "Nhiệm vụ chính"},
                List.of(
                        new String[]{"com.hrmgmt.config", "DatabaseConnection", "Đọc cấu hình db.properties, mở và kiểm tra kết nối JDBC tới SQL Server."},
                        new String[]{"com.hrmgmt.model", "User, Department, Position, Employee, SalaryRecord, DashboardStats", "Biểu diễn cấu trúc thực thể nghiệp vụ và công thức calculateNetSalary."},
                        new String[]{"com.hrmgmt.dao", "UserDAO, DepartmentDAO, PositionDAO, EmployeeDAO, SalaryDAO, StatsDAO", "Thực thi SQL an toàn bằng PreparedStatement và ánh xạ lỗi SQL Server."},
                        new String[]{"com.hrmgmt.service", "AuthService, DepartmentService, PositionService, EmployeeService, SalaryService", "Kiểm tra hợp lệ dữ liệu đầu vào, xử lý quy tắc nghiệp vụ và xuất CSV."},
                        new String[]{"com.hrmgmt.ui", "LoginFrame, MainFrame, DashboardPanel, DepartmentPositionPanel, EmployeePanel, SalaryPanel", "Xây dựng 05 Form giao diện Swing + FlatLaf 3.5.4 hiện đại."},
                        new String[]{"com.hrmgmt.util", "ValidationUtil, DateUtil, FormatUtil, CsvExportUtil, ValidationException", "Cung cấp tiện ích kiểm tra định dạng, ngày dd/MM/yyyy, tiền VND và CSV."}
                ),
                new int[]{2000, 3400, 3671}
        );

        doc.addHeading2("2.4. Thiết kế cơ sở dữ liệu quan hệ trên Microsoft SQL Server");
        doc.addHeading3("2.4.1. Sơ đồ liên kết thực thể (ERD) và quy tắc toàn vẹn tham chiếu");
        doc.addParagraph("Cơ sở dữ liệu HRManagement gồm 5 bảng chính liên kết chặt chẽ với nhau qua các khóa ngoại. Trong đó, bảng dbo.employees tham chiếu tới dbo.departments và dbo.positions với chính sách ON DELETE NO ACTION để bảo vệ dữ liệu danh mục; bảng dbo.salaries tham chiếu tới dbo.employees với chính sách ON UPDATE CASCADE ON DELETE CASCADE và ràng buộc duy nhất theo cặp (emp_id, month, year).");
        doc.addImage(imgDir.resolve("erd_diagram.png"), "Hình 2.5. Sơ đồ liên kết thực thể (ERD) cơ sở dữ liệu HRManagement");

        doc.addHeading3("2.4.2. Đặc tả chi tiết cấu trúc 5 bảng dữ liệu và 2 khung nhìn (Views)");
        addDataDictionaryTables(doc, true);
        doc.addParagraph("Ngoài 5 bảng dữ liệu gốc, cơ sở dữ liệu còn định nghĩa 2 khung nhìn (Views) là dbo.vw_employee_detail (kết nối employees, departments và positions) và dbo.vw_payroll_detail (kết nối salaries, employees, departments và positions). Việc truy vấn qua View giúp các chức năng tìm kiếm đa điều kiện và hiển thị bảng lương trên giao diện luôn đồng nhất, gọn nhẹ và đạt hiệu năng cao.");
        doc.addPageBreak();

        // 8. CHƯƠNG 3
        doc.addChapterTitle("CHƯƠNG 3. PHẦN MỀM THỬ NGHIỆM");

        doc.addHeading2("3.1. Cài đặt môi trường và triển khai cơ sở dữ liệu thực nghiệm");
        doc.addHeading3("3.1.1. Yêu cầu phần cứng, phần mềm và cấu hình kết nối SQL Server");
        doc.addParagraph("Phần mềm được phát triển và chạy thử nghiệm ổn định trên môi trường máy tính cá nhân sử dụng hệ điều hành Windows 11, bộ vi xử lý x64, tối thiểu 4GB RAM, bộ phát triển Java Development Kit 17.0.21, công cụ quản lý dự án Apache Maven 3.9.9 và hệ quản trị cơ sở dữ liệu Microsoft SQL Server 2022 Express đã kích hoạt chế độ xác thực Mixed Mode cùng giao thức mạng TCP/IP tại cổng mặc định 1433.");
        doc.addParagraph("Thông số kết nối được lưu tập trung trong tệp src/main/resources/db.properties với URL kết nối tới localhost:1433, tên cơ sở dữ liệu HRManagement, tài khoản quản trị sa và thời gian chờ đăng nhập 5 giây. Người dùng có thể ghi đè linh hoạt các tham số này thông qua tham số dòng lệnh JVM (-Ddb.url=...) khi triển khai trên máy chủ khác.");

        doc.addHeading3("3.1.2. Quy trình khởi tạo cơ sở dữ liệu và đóng gói thực thi với Maven");
        doc.addParagraph("Để chuẩn bị dữ liệu thử nghiệm thực tế, chương trình Scripts/InitDatabase.java tự động đọc tệp sql/database.sql, tách thành 19 khối lệnh theo từ khóa GO và thực thi tuần tự qua JDBC, tạo sẵn 3 tài khoản đăng nhập, 5 phòng ban, 6 chức vụ, 12 hồ sơ nhân viên tiếng Việt có dấu và 22 bản ghi bảng lương của hai tháng 10/2026 và 11/2026.");
        doc.addParagraph("Sau khi khởi tạo cơ sở dữ liệu, dự án được biên dịch và đóng gói bằng Maven Shade Plugin thành tệp thực thi độc lập target/hr-management-1.0.0-all.jar tích hợp sẵn thư viện FlatLaf 3.5.4 và mssql-jdbc 12.8.1.jre11, kèm tệp kịch bản run_app.bat giúp người dùng nháy đúp chuột là có thể mở phần mềm ngay lập tức.");

        doc.addHeading2("3.2. Kết quả chạy thử nghiệm các Form chức năng của phần mềm");
        doc.addHeading3("3.2.1. Thử nghiệm Form Đăng nhập hệ thống (LoginFrame)");
        doc.addHeading4("3.2.1.1. Kiểm tra kết nối cơ sở dữ liệu và xác thực tài khoản người dùng");
        doc.addParagraph("Khi người dùng khởi chạy ứng dụng, cửa sổ LoginFrame xuất hiện đầu tiên và tự động gọi DatabaseConnection.testConnection() để kiểm tra kết nối tới SQL Server. Nếu kết nối thành công, nhãn trạng thái phía dưới hiển thị chấm xanh kèm địa chỉ máy chủ localhost:1433 / HRManagement. Người dùng có thể bật hoặc tắt tùy chọn Hiện mật khẩu, nhấn nút Kiểm tra SQL Server hoặc nhập tài khoản mẫu (admin / 123456 hoặc hr01 / 123456) để đăng nhập vào màn hình chính.");
        doc.addImage(imgDir.resolve("screen_01_login.png"), "Hình 3.1. Giao diện Form Đăng nhập kết nối thành công tới SQL Server HRManagement");

        doc.addHeading3("3.2.2. Thử nghiệm Màn hình chính và Tổng quan thống kê (MainFrame & DashboardPanel)");
        doc.addParagraph("Sau khi xác thực thành công, hệ thống đóng cửa sổ đăng nhập và mở cửa sổ chính MainFrame với thanh tiêu đề hiển thị họ tên và vai trò người dùng đang làm việc, thanh Menu cho phép mở từng Form chức năng dưới dạng cửa sổ độc lập (JFrame), nút Làm mới (F5) và nút Đăng xuất. Tab đầu tiên là Tổng quan hệ thống hiển thị 4 thẻ KPI nổi bật (12 nhân viên, 11 nhân viên đang làm việc, 5 phòng ban / 6 chức vụ, Quỹ lương tháng 11/2026 là 217.826.923 đ) cùng biểu đồ cột ngang Java2D và bảng tổng hợp quỹ lương theo từng phòng ban.");
        doc.addImage(imgDir.resolve("screen_02_dashboard.png"), "Hình 3.2. Màn hình chính và Tổng quan thống kê nhân sự – quỹ lương theo phòng ban");

        doc.addHeading3("3.2.3. Thử nghiệm Form Quản lý Phòng ban và Chức vụ (DepartmentPositionPanel)");
        doc.addParagraph("Form Quản lý Phòng ban và Chức vụ được thiết kế bố cục hai cột song song trực quan, cho phép người quản trị theo dõi và cập nhật đồng thời cơ cấu phòng ban (bên trái) lẫn thang bậc chức vụ và lương cơ bản (bên phải). Mỗi bảng đều cung cấp đầy đủ bốn thao tác Thêm, Sửa, Xóa, Làm mới và ô Tìm kiếm nhanh theo mã hoặc tên. Khi người dùng chọn một dòng bất kỳ trên bảng, thông tin chi tiết được nạp ngay lên biểu mẫu phía trên, đồng thời khóa ô mã để tránh sửa nhầm khóa chính.");
        doc.addImage(imgDir.resolve("screen_03_department_position.png"), "Hình 3.3. Giao diện Form Quản lý Phòng ban và Chức vụ với dữ liệu thực tế");

        doc.addHeading3("3.2.4. Thử nghiệm Form Quản lý Hồ sơ Nhân sự (EmployeePanel)");
        doc.addParagraph("Form Quản lý Hồ sơ Nhân sự là phân hệ trọng tâm lưu trữ toàn bộ thông tin lý lịch và công tác của cán bộ nhân viên. Biểu mẫu nhập liệu gồm 11 trường thông tin chuẩn hóa (Mã NV, Họ và tên, Ngày sinh dd/MM/yyyy, Giới tính, Số điện thoại, Email, Phòng ban, Chức vụ, Ngày vào làm, Trạng thái làm việc và Địa chỉ) cùng các nút Thêm nhân viên, Cập nhật, Xóa, Làm mới form và Xuất Excel (.csv).");
        doc.addImage(imgDir.resolve("screen_04_employee_crud.png"), "Hình 3.4. Giao diện Form Quản lý Hồ sơ Nhân sự khi chọn bản ghi NV001");
        doc.addParagraph("Khu vực Tìm kiếm và Lọc danh sách nhân sự cho phép tra cứu linh hoạt theo từ khóa (tìm trên cả mã NV, họ tên, số điện thoại, email, địa chỉ), lọc đồng thời theo Phòng ban, Chức vụ, Trạng thái và sắp xếp danh sách. Hình 3.5 minh họa kết quả lọc riêng nhân sự thuộc Phòng Kỹ thuật - Phần mềm (PB04) trả về chính xác 4 nhân viên.");
        doc.addImage(imgDir.resolve("screen_05_employee_search.png"), "Hình 3.5. Kết quả tìm kiếm và lọc danh sách nhân sự thuộc Phòng Kỹ thuật - Phần mềm");

        doc.addHeading3("3.2.5. Thử nghiệm Form Quản lý Chấm công và Tính lương (SalaryPanel)");
        doc.addParagraph("Form Chấm công và Tính lương kết nối trực tiếp dữ liệu chức vụ của từng nhân viên để tự động điền Lương cơ bản và Phụ cấp chức vụ tương ứng. Kế toán hoặc cán bộ nhân sự chỉ cần nhập Số ngày công, Giờ tăng ca, Tiền thưởng và Khấu trừ; giá trị Thực lĩnh dự kiến sẽ tự động tính toán lại ngay tức thì theo công thức chuẩn bằng BigDecimal. Hệ thống hỗ trợ lọc bảng lương theo tháng, năm, phòng ban, từ khóa, nút Tính lương nhanh cả tháng và xuất bảng lương ra tệp CSV không lỗi font tiếng Việt.");
        doc.addImage(imgDir.resolve("screen_06_salary_payroll.png"), "Hình 3.6. Giao diện Form Quản lý Chấm công và Tính lương kỳ tháng 11/2026");

        doc.addHeading2("3.3. Kịch bản và kết quả kiểm thử phần mềm (Test Cases)");
        doc.addHeading3("3.3.1. Phương pháp kiểm thử dữ liệu đầu vào và ràng buộc cơ sở dữ liệu");
        doc.addParagraph("Ngoài thao tác kiểm thử thủ công trên từng Form giao diện, đồ án còn xây dựng lớp kiểm thử tự động VerifySystemRunner chạy trực tiếp trên cơ sở dữ liệu HRManagement nhằm kiểm tra tính đúng đắn của xác thực đăng nhập, vòng đời Thêm - Sửa - Tìm kiếm - Xóa trên cả ba phân hệ nghiệp vụ, các ngoại lệ kiểm tra hợp lệ (ValidationException), ràng buộc khóa ngoại (ForeignKeyConstraintException), công thức tính lương và định dạng BOM UTF-8 của tệp CSV xuất ra.");

        doc.addHeading3("3.3.2. Bảng tổng hợp 15 ca kiểm thử chức năng thực tế");
        doc.addTable(
                new String[]{"Mã TC", "Chức năng kiểm thử", "Dữ liệu đầu vào / Thao tác", "Kết quả mong đợi", "Đánh giá"},
                List.of(
                        new String[]{"TC01", "Kết nối SQL Server", "Khởi chạy LoginFrame với db.properties", "Hiển thị trạng thái xanh kết nối HRManagement", "Đạt"},
                        new String[]{"TC02", "Đăng nhập hợp lệ", "admin / 123456", "Đăng nhập thành công, mở MainFrame quyền ADMIN", "Đạt"},
                        new String[]{"TC03", "Đăng nhập sai mật khẩu", "admin / wrongpass", "Hiển thị cảnh báo lỗi, không mở MainFrame", "Đạt"},
                        new String[]{"TC04", "Thêm Phòng ban mới", "PB99, Phòng Kiểm thử, 0243999888", "Lưu thành công vào dbo.departments", "Đạt"},
                        new String[]{"TC05", "Sửa thông tin Phòng ban", "Chọn PB99 -> đổi tên -> Sửa PB", "Cập nhật tên mới vào SQL Server", "Đạt"},
                        new String[]{"TC06", "Xóa Phòng ban có nhân viên", "Chọn PB04 -> Xóa PB", "Chặn xóa, cảnh báo ràng buộc khóa ngoại", "Đạt"},
                        new String[]{"TC07", "Thêm Chức vụ mới", "CV99, Lương CB 12.000.000 đ", "Lưu vào dbo.positions, hiển thị đúng định dạng", "Đạt"},
                        new String[]{"TC08", "Thêm Nhân viên hợp lệ", "NV999, SĐT 0988777666, sinh 1996", "Lưu vào dbo.employees, cập nhật Dashboard", "Đạt"},
                        new String[]{"TC09", "Kiểm tra tuổi nhân viên", "NV999 có ngày sinh 01/01/2015", "Từ chối vì chưa đủ 18 tuổi lao động", "Đạt"},
                        new String[]{"TC10", "Tìm kiếm & Lọc nhân sự", "Lọc phòng PB04 kết hợp từ khóa", "Hiển thị đúng 4 nhân viên phòng PB04", "Đạt"},
                        new String[]{"TC11", "Cập nhật hồ sơ nhân viên", "Đổi SĐT và địa chỉ NV999 -> Cập nhật", "Cập nhật thành công trong SQL Server", "Đạt"},
                        new String[]{"TC12", "Xóa hồ sơ nhân viên", "Chọn NV999 -> Xóa -> Đồng ý", "Xóa bản ghi NV999 khỏi cơ sở dữ liệu", "Đạt"},
                        new String[]{"TC13", "Kiểm tra công thức tính lương", "LCB 15tr, PC 1.2tr, 26 công, 4h OT, thưởng 500k, trừ 100k", "Thực lĩnh chính xác = 16.800.000 đ", "Đạt"},
                        new String[]{"TC14", "Tính lương nhanh cả tháng", "Chọn Tháng/Năm -> Tính lương nhanh", "Tạo tự động bảng lương cho NV đang làm việc", "Đạt"},
                        new String[]{"TC15", "Xuất báo cáo Excel CSV", "Nhấn Xuất Excel (.csv) ở Nhân sự/Lương", "Sinh tệp UTF-8 BOM, mở tiếng Việt rõ dấu", "Đạt"}
                ),
                new int[]{800, 1900, 2500, 2971, 900}
        );

        doc.addHeading2("3.4. Đánh giá tổng thể chất lượng phần mềm sau thử nghiệm");
        doc.addParagraph("Qua quá trình biên dịch với Maven và kiểm thử toàn diện trên dữ liệu thực, phần mềm Quản lý Nhân sự vận hành ổn định, giao diện FlatLaf thân thiện, phản hồi nhanh, không phát sinh ngoại lệ không kiểm soát. Tất cả yêu cầu cốt lõi về số lượng Form (05 Form/Màn hình), kết nối CSDL SQL Server, bộ chức năng Thêm - Sửa - Xóa - Tìm kiếm và tính năng mở rộng (biểu đồ thống kê, tính lương nhanh hàng loạt, xuất CSV UTF-8 BOM) đều hoạt động chính xác.");
        doc.addPageBreak();

        // 9. KẾT LUẬN ĐỀ TÀI
        doc.addChapterTitle("KẾT LUẬN ĐỀ TÀI");
        doc.addParagraph("Những kết quả đạt được của đồ án: Sau thời gian nghiên cứu lý thuyết, phân tích nghiệp vụ và lập trình hoàn thiện, đồ án \"Xây dựng phần mềm Quản lý Nhân sự bằng ngôn ngữ Java và SQL Server\" đã hoàn thành toàn bộ các mục tiêu đề ra ban đầu:");
        doc.addBullet("Về mặt cơ sở dữ liệu: ", "Xây dựng hoàn chỉnh cơ sở dữ liệu HRManagement trên Microsoft SQL Server 2022 gồm 5 bảng chuẩn hóa (users, departments, positions, employees, salaries) và 2 View tổng hợp với đầy đủ khóa chính, khóa ngoại, ràng buộc toàn vẹn và bộ dữ liệu mẫu thực tế.");
        doc.addBullet("Về mặt kiến trúc và mã nguồn: ", "Cài đặt đầy đủ kiến trúc 3 tầng UI - Service - DAO sử dụng JDBC PreparedStatement an toàn, xử lý chặt chẽ mọi ràng buộc dữ liệu đầu vào và đóng gói thành tệp JAR thực thi độc lập cùng bộ kịch bản khởi chạy một chạm trên Windows.");
        doc.addBullet("Về mặt giao diện và trải nghiệm: ", "Hoàn thiện 05 Form/Màn hình giao diện Swing + FlatLaf 3.5.4 hiện đại, có hỗ trợ mở từng Form thành cửa sổ riêng biệt, biểu đồ thống kê trực quan và xuất báo cáo CSV tương thích tốt với Excel.");
        doc.addParagraph("Một số hạn chế còn tồn tại: Bên cạnh những kết quả đạt được, phần mềm vẫn còn một số hạn chế mang tính thực tế do giới hạn thời gian thực hiện đồ án môn học: mật khẩu tài khoản người dùng đang lưu dạng chuỗi thường để thuận tiện kiểm thử đồ án thay vì băm một chiều; hệ thống mới tập trung ở phạm vi ứng dụng desktop nội bộ một máy chủ SQL Server và chưa kết nối trực tiếp với thiết bị máy chấm công vân tay hay thẻ từ vật lý.");
        doc.addParagraph("Hướng nghiên cứu và phát triển phần mềm trong tương lai: Trong các giai đoạn nâng cấp tiếp theo, phần mềm có thể mở rộng thêm nhiều tính năng thực tiễn giá trị cao như tích hợp thuật toán băm mật khẩu BCrypt và nhật ký thao tác hệ thống (Audit Log); bổ sung phân hệ quản lý hợp đồng lao động, khen thưởng - kỷ luật và đơn xin nghỉ phép trực tuyến; tích hợp đọc dữ liệu chấm công từ tệp máy chấm công và gửi phiếu lương định kỳ hàng tháng tự động qua Email tới từng nhân viên.");
        doc.addPageBreak();

        // 10. TÀI LIỆU THAM KHẢO
        doc.addChapterTitle("TÀI LIỆU THAM KHẢO");
        doc.addParagraph("Danh mục các giáo trình, tài liệu chính thức và nguồn tham khảo kỹ thuật được sử dụng trong quá trình xây dựng phần mềm và biên soạn báo cáo:");
        doc.addBullet("[1] ", "Giáo trình Lập trình Java và Đồ án phần mềm Java, Khoa Công nghệ Thông tin, Trường Đại học Kinh doanh và Công nghệ Hà Nội (HUBT), 2025.");
        doc.addBullet("[2] ", "Cay S. Horstmann, Core Java Volume I: Fundamentals (12th Edition), Pearson Education, 2022.");
        doc.addBullet("[3] ", "Oracle Corporation, The Java Tutorials - Creating a GUI With Swing & JDBC Database Access, docs.oracle.com/javase/tutorial.");
        doc.addBullet("[4] ", "FormDev Software GmbH, FlatLaf - Flat Look and Feel for Java Swing Applications (Version 3.5.4), formdev.com/flatlaf.");
        doc.addBullet("[5] ", "Microsoft Corporation, Microsoft JDBC Driver for SQL Server Documentation (Version 12.8), learn.microsoft.com/sql/connect/jdbc.");
        doc.addBullet("[6] ", "Microsoft Corporation, Transact-SQL Reference & Relational Database Design on SQL Server 2022, learn.microsoft.com/sql.");
        doc.addBullet("[7] ", "Apache Software Foundation, Apache Maven Project Management & Shade Plugin Guide (Version 3.9.9), maven.apache.org.");
        doc.addBullet("[8] ", "Ian Sommerville, Software Engineering (10th Edition) - Architectural Design & Software Testing, Pearson, 2016.");

        doc.writeTo(outFile);
        System.out.println("Đã xuất " + outFile.getFileName() + " (ước lượng " + doc.getEstimatedPageCount() + " trang)");
    }

    private static void addDataDictionaryTables(DocxBuilder doc, boolean asLevel4) {
        addTableTitle(doc, asLevel4, "2.4.2.1. Đặc tả bảng tài khoản người dùng (dbo.users)", "3.1. Bảng dbo.users (Quản lý tài khoản người dùng)");
        doc.addTable(
                new String[]{"Tên cột", "Kiểu dữ liệu", "Ràng buộc", "Mô tả"},
                List.of(
                        new String[]{"user_id", "INT IDENTITY(1,1)", "PRIMARY KEY", "Mã tài khoản tự tăng"},
                        new String[]{"username", "VARCHAR(50)", "NOT NULL, UNIQUE", "Tên đăng nhập hệ thống"},
                        new String[]{"password", "VARCHAR(100)", "NOT NULL", "Mật khẩu đăng nhập"},
                        new String[]{"full_name", "NVARCHAR(100)", "NOT NULL", "Họ tên người dùng"},
                        new String[]{"role", "VARCHAR(20)", "CHECK ('ADMIN','HR')", "Vai trò phân quyền"},
                        new String[]{"active", "BIT", "DEFAULT 1", "Trạng thái kích hoạt (1: Hoạt động)"}
                ),
                new int[]{1700, 1900, 2300, 3171}
        );

        addTableTitle(doc, asLevel4, "2.4.2.2. Đặc tả bảng phòng ban (dbo.departments)", "3.2. Bảng dbo.departments (Quản lý Phòng ban)");
        doc.addTable(
                new String[]{"Tên cột", "Kiểu dữ liệu", "Ràng buộc", "Mô tả"},
                List.of(
                        new String[]{"dept_id", "VARCHAR(20)", "PRIMARY KEY", "Mã phòng ban (ví dụ: PB01)"},
                        new String[]{"dept_name", "NVARCHAR(100)", "NOT NULL, UNIQUE", "Tên phòng ban"},
                        new String[]{"phone", "VARCHAR(15)", "NULL", "Số điện thoại nội bộ phòng ban"},
                        new String[]{"description", "NVARCHAR(255)", "NULL", "Mô tả chức năng, nhiệm vụ"}
                ),
                new int[]{1700, 1900, 2300, 3171}
        );

        addTableTitle(doc, asLevel4, "2.4.2.3. Đặc tả bảng chức vụ (dbo.positions)", "3.3. Bảng dbo.positions (Quản lý Chức vụ)");
        doc.addTable(
                new String[]{"Tên cột", "Kiểu dữ liệu", "Ràng buộc", "Mô tả"},
                List.of(
                        new String[]{"pos_id", "VARCHAR(20)", "PRIMARY KEY", "Mã chức vụ (ví dụ: CV01)"},
                        new String[]{"pos_name", "NVARCHAR(100)", "NOT NULL, UNIQUE", "Tên chức vụ"},
                        new String[]{"base_salary", "DECIMAL(15,2)", "NOT NULL, CHECK >= 0", "Lương cơ bản chuẩn (VND)"},
                        new String[]{"allowance", "DECIMAL(15,2)", "NOT NULL, CHECK >= 0", "Phụ cấp chức vụ hàng tháng"}
                ),
                new int[]{1700, 1900, 2300, 3171}
        );

        addTableTitle(doc, asLevel4, "2.4.2.4. Đặc tả bảng hồ sơ nhân viên (dbo.employees)", "3.4. Bảng dbo.employees (Quản lý Hồ sơ Nhân viên)");
        doc.addTable(
                new String[]{"Tên cột", "Kiểu dữ liệu", "Ràng buộc", "Mô tả"},
                List.of(
                        new String[]{"emp_id", "VARCHAR(20)", "PRIMARY KEY", "Mã nhân viên (ví dụ: NV001)"},
                        new String[]{"full_name", "NVARCHAR(100)", "NOT NULL", "Họ và tên nhân viên"},
                        new String[]{"dob", "DATE", "NOT NULL", "Ngày sinh"},
                        new String[]{"gender", "NVARCHAR(10)", "CHECK (Nam, Nữ, Khác)", "Giới tính"},
                        new String[]{"phone", "VARCHAR(15)", "NOT NULL", "Số điện thoại liên hệ"},
                        new String[]{"email", "VARCHAR(100)", "NOT NULL", "Địa chỉ email công việc"},
                        new String[]{"address", "NVARCHAR(255)", "NOT NULL", "Địa chỉ thường trú"},
                        new String[]{"hire_date", "DATE", "NOT NULL", "Ngày vào làm việc"},
                        new String[]{"dept_id", "VARCHAR(20)", "FK -> departments", "Mã phòng ban trực thuộc"},
                        new String[]{"pos_id", "VARCHAR(20)", "FK -> positions", "Mã chức vụ đảm nhiệm"},
                        new String[]{"status", "NVARCHAR(30)", "CHECK trạng thái", "Đang làm việc / Tạm nghỉ / Đã nghỉ việc"}
                ),
                new int[]{1700, 1900, 2300, 3171}
        );

        addTableTitle(doc, asLevel4, "2.4.2.5. Đặc tả bảng chấm công và lương tháng (dbo.salaries)", "3.5. Bảng dbo.salaries (Quản lý Chấm công & Bảng lương)");
        doc.addTable(
                new String[]{"Tên cột", "Kiểu dữ liệu", "Ràng buộc", "Mô tả"},
                List.of(
                        new String[]{"salary_id", "INT IDENTITY(1,1)", "PRIMARY KEY", "Mã bảng lương tự tăng"},
                        new String[]{"emp_id", "VARCHAR(20)", "FK -> employees (CASCADE)", "Mã nhân viên"},
                        new String[]{"month", "INT", "CHECK 1..12, UNIQUE(emp,m,y)", "Tháng tính lương"},
                        new String[]{"year", "INT", "CHECK 2020..2100", "Năm tính lương"},
                        new String[]{"work_days", "INT", "CHECK 0..31", "Số ngày công thực tế"},
                        new String[]{"overtime_hours", "DECIMAL(5,1)", "CHECK 0..200", "Số giờ tăng ca trong tháng"},
                        new String[]{"base_salary", "DECIMAL(15,2)", "NOT NULL, >= 0", "Lương cơ bản tại kỳ tính"},
                        new String[]{"allowance", "DECIMAL(15,2)", "NOT NULL, >= 0", "Phụ cấp tại kỳ tính"},
                        new String[]{"bonus", "DECIMAL(15,2)", "NOT NULL, >= 0", "Tiền thưởng"},
                        new String[]{"deduction", "DECIMAL(15,2)", "NOT NULL, >= 0", "Khoản khấu trừ"},
                        new String[]{"net_salary", "DECIMAL(15,2)", "NOT NULL, >= 0", "Lương thực lĩnh cuối cùng"},
                        new String[]{"note", "NVARCHAR(255)", "NULL", "Ghi chú công/lương"}
                ),
                new int[]{1700, 1900, 2300, 3171}
        );
    }

    private static void addTableTitle(DocxBuilder doc, boolean asLevel4, String level4Title, String level2Title) {
        if (asLevel4) {
            doc.addHeading4(level4Title);
        } else {
            doc.addHeading2(level2Title);
        }
    }
}
