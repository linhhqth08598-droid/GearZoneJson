# Giai đoạn 1: Dùng sẵn image Tomcat 10.1 + JDK 21 để biên dịch (có sẵn servlet-api.jar chuẩn)
FROM tomcat:10.1-jdk21-temurin AS build
WORKDIR /app

COPY src ./src
COPY web ./web

# Tạo thư mục chứa thư viện và class biên dịch
RUN mkdir -p web/WEB-INF/lib build/WEB-INF/classes

# Tải 5 thư viện trong WEB-INF/lib bằng curl (-fSL giúp báo lỗi ngay nếu link sai)
RUN curl -fSL -o web/WEB-INF/lib/gson-2.13.1.jar \
    https://maven.org && \
    curl -fSL -o web/WEB-INF/lib/jakarta.activation-2.0.1.jar \
    https://maven.org && \
    curl -fSL -o web/WEB-INF/lib/jakarta.mail-2.0.1.jar \
    https://maven.org && \
    curl -fSL -o web/WEB-INF/lib/jakarta.servlet.jsp.jstl-3.0.1.jar \
    https://maven.org && \
    curl -fSL -o web/WEB-INF/lib/jakarta.servlet.jsp.jstl-api-3.0.2.jar \
    https://maven.org

# Biên dịch toàn bộ file .java bằng chính thư viện của Tomcat (/usr/local/tomcat/lib/*)
RUN find src/java -name "*.java" > sources.txt && \
    javac -encoding UTF-8 -cp "web/WEB-INF/lib/*:/usr/local/tomcat/lib/*" -d build/WEB-INF/classes @sources.txt

# Copy các file tài nguyên khác trong src/ (nếu có) và xóa file .java thừa
RUN cp -r src/* build/WEB-INF/classes/ 2>/dev/null || true
RUN rm -rf build/WEB-INF/classes/java build/WEB-INF/classes/conf

# Copy toàn bộ thư mục web (index.jsp, views/, META-INF/, WEB-INF/lib) vào build
RUN cp -r web/* build/

# Đóng gói thành ROOT.war
RUN jar -cvf ROOT.war -C build .

# Giai đoạn 2: Chạy trên Tomcat 10.1 + JDK 21
FROM tomcat:10.1-jdk21-temurin
WORKDIR /usr/local/tomcat

# Cài unzip để giải nén ROOT.war, xóa app mặc định của Tomcat
RUN apt-get update && apt-get install -y --no-install-recommends unzip && rm -rf /var/lib/apt/lists/* && \
    rm -rf webapps/* && mkdir -p webapps/ROOT

COPY --from=build /app/ROOT.war /tmp/ROOT.war
RUN unzip -q /tmp/ROOT.war -d webapps/ROOT && rm /tmp/ROOT.war

# Tạo sẵn các thư mục dữ liệu để tránh lỗi thiếu thư mục khi chạy
RUN mkdir -p /usr/local/tomcat/GearZoneDataJson

COPY entrypoint.sh /entrypoint.sh
RUN sed -i 's/\r$//' /entrypoint.sh && chmod +x /entrypoint.sh

CMD ["/entrypoint.sh"]
