# Use the full JDK image so we can run .java files directly
FROM eclipse-temurin:21-jdk-jammy

# Set the working directory inside the container
WORKDIR /app

# Copy the Java source file and the background image into the container
COPY UrlShortener.java .
COPY background.jpg .

# Expose the port (Render will override this, but it's good practice)
EXPOSE 8080

# Run the Java application directly from source
# (Java 11+ supports running single-file source code without explicit javac)
CMD ["java", "UrlShortener.java"]
