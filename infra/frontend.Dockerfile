# 프론트엔드 이미지: Vite로 빌드한 정적 파일을 Nginx가 서빙하고 /api는 백엔드로 프록시한다.
# 빌드 컨텍스트는 저장소 루트다: docker build -f infra/frontend.Dockerfile .
# (frontend/ 소스는 읽기만 하고 수정하지 않는다. 담당: infra는 백엔드 쪽, frontend/는 Codex)
FROM node:24-alpine AS build
WORKDIR /app
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/ ./

# 이 값들은 빌드 시점에 번들에 박힌다. 비밀값을 넣으면 안 된다.
# VITE_PRODUCT_DATA_SOURCE가 api가 아니면 상품 데이터를 mock(가짜 데이터)으로 보여 주므로 배포 빌드는 api여야 한다.
ARG VITE_API_BASE_URL=/api
ARG VITE_PRODUCT_DATA_SOURCE=api
ENV VITE_API_BASE_URL=$VITE_API_BASE_URL \
    VITE_PRODUCT_DATA_SOURCE=$VITE_PRODUCT_DATA_SOURCE
RUN npm run build

FROM nginx:1.28-alpine
COPY infra/nginx/default.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
