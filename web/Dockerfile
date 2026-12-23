# Stage 1: build the Angular app with Node.
FROM node:24-alpine AS build
WORKDIR /build

# Dependencies change less often than code, so they get their own cached layer.
COPY package.json package-lock.json ./
RUN npm ci

COPY . .
RUN npm run build

# Stage 2: serve the static files with nginx. This image runs as a user without root rights,
# so it listens on 8080 instead of 80. Node is not part of the final image.
FROM nginxinc/nginx-unprivileged:stable-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /build/dist/web/browser/ /usr/share/nginx/html/
EXPOSE 8080
