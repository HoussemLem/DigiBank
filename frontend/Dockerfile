FROM node:22-alpine AS build
WORKDIR /app
COPY package*.json ./
RUN npm ci
COPY . .
ARG VITE_KEYCLOAK_ISSUER=http://localhost:8180/realms/digibank
ARG VITE_KEYCLOAK_CLIENT_ID=digibank-frontend
ENV VITE_KEYCLOAK_ISSUER=${VITE_KEYCLOAK_ISSUER}
ENV VITE_KEYCLOAK_CLIENT_ID=${VITE_KEYCLOAK_CLIENT_ID}
RUN npm run build

FROM nginx:1.27-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
