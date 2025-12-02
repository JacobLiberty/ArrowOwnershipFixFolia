#!/bin/bash

# Quick setup script for local Folia test server
# Usage: ./setup-folia-test.sh

set -e

echo "=== Folia Test Server Setup ==="
echo ""

# Check Java
if ! command -v java &> /dev/null; then
    echo "❌ Java not found. Please install Java 17+ first."
    exit 1
fi

JAVA_VERSION=$(java -version 2>&1 | head -n 1 | cut -d'"' -f2 | cut -d'.' -f1)
if [ "$JAVA_VERSION" -lt 17 ]; then
    echo "❌ Java 17+ required. Found Java $JAVA_VERSION"
    exit 1
fi

echo "✅ Java found: $(java -version 2>&1 | head -n 1)"

# Create server directory
SERVER_DIR="$HOME/folia-test-server"
echo "📁 Creating server directory: $SERVER_DIR"
mkdir -p "$SERVER_DIR"
cd "$SERVER_DIR"

# Create plugins directory
mkdir -p plugins

# Copy plugin JAR
PLUGIN_JAR="target/arrow-ownership-fix-1.0.jar"
if [ ! -f "../ArrowOwnershipFix/$PLUGIN_JAR" ]; then
    # Try from current directory
    if [ -f "$PLUGIN_JAR" ]; then
        cp "$PLUGIN_JAR" plugins/
        echo "✅ Plugin JAR copied"
    else
        echo "⚠️  Plugin JAR not found. Please build it first: mvn clean package"
        echo "   Then copy target/arrow-ownership-fix-1.0.jar to $SERVER_DIR/plugins/"
    fi
else
    cp "../ArrowOwnershipFix/$PLUGIN_JAR" plugins/
    echo "✅ Plugin JAR copied"
fi

# Create start script
cat > start.sh << 'EOF'
#!/bin/bash
# Find Folia JAR
FOLIA_JAR=$(ls folia-*.jar 2>/dev/null | head -1)

if [ -z "$FOLIA_JAR" ]; then
    echo "❌ Folia JAR not found!"
    echo "   Please download Folia 1.21.6 from: https://papermc.io/downloads/folia"
    echo "   Place it in this directory: $(pwd)"
    exit 1
fi

echo "🚀 Starting Folia server..."
echo "   JAR: $FOLIA_JAR"
echo "   Memory: 1-2GB"
echo ""
java -Xms1G -Xmx2G -jar "$FOLIA_JAR" nogui
EOF

chmod +x start.sh
echo "✅ Start script created"

# Create server.properties if it doesn't exist
if [ ! -f server.properties ]; then
    echo "📝 Creating server.properties..."
    cat > server.properties << 'EOF'
#Minecraft server properties
online-mode=false
spawn-protection=0
difficulty=peaceful
max-players=20
view-distance=10
simulation-distance=10
EOF
    echo "✅ server.properties created (optimized for testing)"
fi

echo ""
echo "=== Setup Complete ==="
echo ""
echo "Next steps:"
echo "1. Download Folia 1.21.6 from: https://papermc.io/downloads/folia"
echo "2. Place the Folia JAR in: $SERVER_DIR"
echo "3. Run: cd $SERVER_DIR && ./start.sh"
echo "4. Accept EULA (edit eula.txt and set eula=true)"
echo "5. Start server again and test!"
echo ""
echo "Server directory: $SERVER_DIR"

