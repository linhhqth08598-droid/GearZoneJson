# Giai đoạn 1: Biên dịch code với JDK 21
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

COPY src ./src
COPY web ./web

# Tạo thư mục chứa thư viện và class biên dịch
RUN mkdir -p web/WEB-INF/lib build/WEB-INF/classes

# Tải 5 thư viện trong WEB-INF/lib + servlet-api để biên dịch
RUN apt-get update && apt-get install -y --no-install-recommends wget ca-certificates && \
    wget -q -P web/WEB-INF/lib \
    https://maven.org \
    https://maven.org \
    https://maven.org \
    https://maven.org \
    https://maven.org && \
    wget -q -O /tmp/servlet-api.jar \
    https://maven.org

# Biên dịch toàn bộ file .java trong 5 package
RUN find src/java -name "*.java" > sources.txt && \
    javac -encoding UTF-8 -cp "web/WEB-INF/lib/*:/tmp/servlet-api.jar" -d build/WEB-INF/classes @sources.txt

# Copy các file tài nguyên khác trong src/ (nếu có) và xóa file .java thừa
RUN cp -r src/* build/WEB-INF/classes/ 2>/dev/null || true
RUN rm -rf build/WEB-INF/classes/java build/WEB-INF/classes/conf

# Copy toàn bộ thư mục web (index.jsp, views/, META-INF/, WEB-INF/lib) vào build
RUN cp -r web/* build/

# Đóng gói thành ROOT.war
RUN jar -cvf ROOT.war -C build .

# Giai đoạn 2: Chạy trên Tomcat 10.1 + JDK 21 (Bản chuẩn Ubuntu, không dùng alpine)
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
