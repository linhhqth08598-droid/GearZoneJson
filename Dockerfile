# Giai đoạn 1: Dùng Maven + JDK 21 để tải chuẩn 5 thư viện và biên dịch code
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app

COPY src ./src
COPY web ./web

RUN mkdir -p web/WEB-INF/lib build/WEB-INF/classes

# Dùng Maven tải đúng 5 file .jar chuẩn vào web/WEB-INF/lib và servlet-api vào /tmp
RUN mvn dependency:copy -Dartifact=com.google.code.gson:gson:2.13.1 -DoutputDirectory=web/WEB-INF/lib && \
    mvn dependency:copy -Dartifact=com.sun.activation:jakarta.activation:2.0.1 -DoutputDirectory=web/WEB-INF/lib && \
    mvn dependency:copy -Dartifact=com.sun.mail:jakarta.mail:2.0.1 -DoutputDirectory=web/WEB-INF/lib && \
    mvn dependency:copy -Dartifact=org.glassfish.web:jakarta.servlet.jsp.jstl:3.0.1 -DoutputDirectory=web/WEB-INF/lib && \
    mvn dependency:copy -Dartifact=jakarta.servlet.jsp.jstl:jakarta.servlet.jsp.jstl-api:3.0.2 -DoutputDirectory=web/WEB-INF/lib && \
    mvn dependency:copy -Dartifact=jakarta.servlet:jakarta.servlet-api:6.0.0 -DoutputDirectory=/tmp

# Biên dịch toàn bộ file .java với JDK 21
RUN find src/java -name "*.java" > sources.txt && \
    javac -encoding UTF-8 -cp "web/WEB-INF/lib/*:/tmp/*" -d build/WEB-INF/classes @sources.txt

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

# Xóa app mặc định của Tomcat và dùng chính lệnh 'jar' của JDK 21 để giải nén ROOT.war
RUN rm -rf webapps/* && mkdir -p webapps/ROOT
COPY --from=build /app/ROOT.war /tmp/ROOT.war
RUN cd webapps/ROOT && jar -xf /tmp/ROOT.war && rm /tmp/ROOT.war

# Tạo sẵn thư mục dữ liệu
RUN mkdir -p /usr/local/tomcat/GearZoneDataJson

# Tắt hẳn cổng shutdown 8005 ngay trong bước build image
RUN sed -i 's/port="8005"/port="-1"/g' /usr/local/tomcat/conf/server.xml

# Chạy trực tiếp bằng /bin/sh: tạo 3 file .properties, đổi port Tomcat và khởi động catalina.sh
CMD ["/bin/sh", "-c", "printf '%s\\n' \"$EMAIL_PROPERTIES\" > /usr/local/tomcat/webapps/ROOT/WEB-INF/classes/email.properties && printf '%s\\n' \"$GITHUB_PROPERTIES\" > /usr/local/tomcat/webapps/ROOT/WEB-INF/classes/github.properties && printf '%s\\n' \"$PAYOS_PROPERTIES\" > /usr/local/tomcat/webapps/ROOT/WEB-INF/classes/payos.properties && sed -i \"s/port=\\\"8080\\\"/port=\\\"${PORT:-8080}\\\"/g\" /usr/local/tomcat/conf/server.xml && exec catalina.sh run"]
