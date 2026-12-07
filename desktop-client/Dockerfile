# Imagen de la web. Construir desde desktop-client:  docker build -t vulnfollowup-web .

# Etapa 1: compilar la aplicación Angular
FROM node:22-alpine AS build
WORKDIR /build
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
RUN npm run build -- --configuration production,docker

# Etapa 2: Nginx con los ficheros ya compilados
FROM nginx:stable-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /build/dist/desktop-client/browser /usr/share/nginx/html
EXPOSE 80
