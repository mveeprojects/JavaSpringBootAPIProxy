set -e

if [ ! -f .env ]; then
  echo "--- No .env found, starting without Slack (cp .env.example .env and add your tokens) ---"
fi

echo "--- Running tests and building JAR ---"
./gradlew clean build

echo "--- Shutting down old containers and networks ---"
docker-compose down

echo "--- Building and running application and wiremock ---"
docker-compose up --build -d

echo "--- Startup complete ---"

sleep 1

docker ps -a

echo "Health check: http://localhost/health"
echo "In Slack: /invite @Auxilium to a channel, then @Auxilium (button) or @Auxilium abc (direct query)"
