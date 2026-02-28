#!/bin/bash

# Matter Server Java - Build Script

set -e

echo "==================================="
echo "Matter Server Java - Build Script"
echo "==================================="

# Check for Java
if ! command -v java &> /dev/null; then
    echo "ERROR: Java is not installed. Please install Java 17+."
    echo "  Ubuntu/Debian: sudo apt install openjdk-17-jdk"
    echo "  macOS: brew install openjdk@17"
    echo "  CentOS/RHEL: sudo yum install java-17-openjdk-devel"
    exit 1
fi

# Check for Maven
if ! command -v mvn &> /dev/null; then
    echo "ERROR: Maven is not installed. Please install Maven 3.8+."
    echo "  Ubuntu/Debian: sudo apt install maven"
    echo "  macOS: brew install maven"
    echo "  CentOS/RHEL: sudo yum install maven"
    exit 1
fi

echo "Java version:"
java -version

echo ""
echo "Maven version:"
mvn -version

echo ""
echo "Building project..."
mvn clean package -DskipTests

echo ""
echo "Build complete!"
echo ""
echo "To run the example:"
echo "  java -jar target/matter-server-java-1.0.0-SNAPSHOT.jar"
echo ""
echo "To run tests:"
echo "  mvn test"
