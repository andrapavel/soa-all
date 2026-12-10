# Builds one micro frontend and serves it with nginx.
#   docker build --build-arg APP=app1-home  -t soa/app1-home .
#   docker build --build-arg APP=app2-store -t soa/app2-store .
#   docker build --build-arg APP=app3-orders -t soa/app3-orders .
FROM node:22-slim AS build
ENV NODE_OPTIONS=--openssl-legacy-provider \
    NG_CLI_ANALYTICS=false
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm install --no-audit --no-fund
COPY . .
ARG APP
RUN rm -rf dist \
 && npx ng build utils \
 && npx ng build ${APP}

FROM nginx:alpine
ARG APP
COPY nginx-spa.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist/${APP} /usr/share/nginx/html
EXPOSE 80
