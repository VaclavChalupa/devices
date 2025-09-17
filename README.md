# Devices App

## Build & Test

```shell
./gradlew clean build
```

## Running Locally

```shell
# start postgres with docker compose
docker compose -f dev/docker-compose.yml up -d

# start app using bootRun & Gradle (specify the dev profile)
./gradlew bootRun --args='--spring.profiles.active=dev'
```

## REST API

Currently (dummy) basic auth is required, default values for local run:
* username: `devices`
* password: `devices`

### Register Device

```shell
curl -X POST "http://localhost:8080/api/devices" \
  -u devices:devices \
  -H "Content-Type: application/json" \
  -d '{"macAddress": "3A:5F:8C:1D:9B:E8", "deviceType": "Gateway"}' \
  -v
```

Available values for `deviceType`:
* `Gateway`
* `Switch`
* `Access Point`

For uplink reference use (the referenced device must exist before):
```shell
curl -X POST "http://localhost:8080/api/devices" \
  -u devices:devices \
  -H "Content-Type: application/json" \
  -d '{"macAddress": "3A:5F:8C:1D:9B:E9", "deviceType": "Switch", "uplinkMacAddress": "3A:5F:8C:1D:9B:E8"}' \
  -v
```

### Get All Devices
```shell
curl -X GET "http://localhost:8080/api/devices" \
-u devices:devices \
-H "Accept: application/json" \
-v
```

### Get Device By Mac Address
```shell
curl -X GET "http://localhost:8080/api/devices/3A:5F:8C:1D:9B:E8" \
-u devices:devices \
-H "Accept: application/json" \
-v
```

### Get Devices Tree
```shell
curl -X GET "http://localhost:8080/api/devices/tree" \
-u devices:devices \
-H "Accept: application/json" \
-v
```

### Get Devices Tree From Selected Device
```shell
curl -X GET "http://localhost:8080/api/devices/tree/3A:5F:8C:1D:9B:E8" \
-u devices:devices \
-H "Accept: application/json" \
-v
```
