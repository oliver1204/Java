#!/usr/bin/env bash
# 编译 springmvc 课程项目并用 Tomcat 9 启动（前台运行，Ctrl+C 停止）
# 访问：http://localhost:8080/springmvc/
set -euo pipefail
cd "$(dirname "$0")"

export CATALINA_HOME="$HOME/.local/opt/apache-tomcat-9.0.125"
APP="$PWD/build/springmvc"

# 1. 准备 web 目录（jsp、静态资源、WEB-INF 配置和 jar）
rm -rf build && mkdir -p "$APP/WEB-INF/classes"
rsync -a --exclude '*(1)*' --exclude 'servlet-api.jar' web/ "$APP/"
# hibernate-validator 5.0 依赖 JAXB，JDK 11+ 已移除，需要补上这个 jar
JAXB="$HOME/.m2/repository/javax/xml/bind/jaxb-api/2.3.1/jaxb-api-2.3.1.jar"
[ -f "$JAXB" ] || mvn -q dependency:get -Dartifact=javax.xml.bind:jaxb-api:2.3.1
cp "$JAXB" "$APP/WEB-INF/lib/"

# 2. 编译 Java 源码（跳过课程资料里重复的 "(1)" 文件）
#    --release 17：Spring 5.3.8 读不了 Java 21 编译出的 class 文件
find src -name '*.java' ! -name '*(1)*' > build/sources.txt
javac --release 17 -encoding UTF-8 -nowarn -proc:none \
      -cp "web/WEB-INF/lib/*" -d "$APP/WEB-INF/classes" @build/sources.txt

# 3. 复制 src 下的配置文件（如 i18n.properties）到 classpath
rsync -a --exclude '*.java' --exclude '*(1)*' src/ "$APP/WEB-INF/classes/"

# 4. 告诉 Tomcat：/springmvc 这个工程路径对应 build/springmvc 目录
mkdir -p "$CATALINA_HOME/conf/Catalina/localhost"
echo "<Context docBase=\"$APP\" reloadable=\"false\"/>" > "$CATALINA_HOME/conf/Catalina/localhost/springmvc.xml"

echo ">>> 启动中，打开 http://localhost:8080/springmvc/ ，Ctrl+C 停止"
if [ "${1:-}" = "debug" ]; then
  # 调试模式：开放 5005 端口，在 IDEA 里用 Remote JVM Debug 连接后断点即可生效
  export JPDA_ADDRESS="localhost:5005" JPDA_TRANSPORT="dt_socket"
  echo ">>> 调试端口 5005 已开放，在 IDEA 里 Debug「Remote JVM Debug」配置连接"
  exec "$CATALINA_HOME/bin/catalina.sh" jpda run
fi
exec "$CATALINA_HOME/bin/catalina.sh" run
