FROM node:24-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY . .
RUN npm run build

# Only the static files, for copying onto a server:
#   docker build --target dist --output <folder> frontend
FROM scratch AS dist
COPY --from=build /app/dist /

# Development stack: serves the files and forwards /api
FROM nginx:1.30-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html
