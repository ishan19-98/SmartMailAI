# ---- Build stage ----
FROM node:24-alpine AS build
WORKDIR /build

# Dependencies are installed in their own layer, so a code change does not install them again
COPY package.json package-lock.json ./
RUN npm ci

COPY public/ public/
COPY src/ src/
# React bakes this into the JavaScript at build time; it cannot be changed when the container starts.
# /api is the path that nginx.conf forwards to the backend.
ARG REACT_APP_BASE_URL=/api
ENV REACT_APP_BASE_URL=$REACT_APP_BASE_URL
RUN npm run build

# ---- Run stage ----
FROM nginx:stable-alpine

# Where nginx forwards /api requests; can be changed with "docker run -e". No trailing slash.
ENV BACKEND_URL=http://smart-mail:8080

# The nginx image fills in ${BACKEND_URL} and writes /etc/nginx/conf.d/default.conf at startup
COPY nginx.conf /etc/nginx/templates/default.conf.template
COPY --from=build /build/build /usr/share/nginx/html

EXPOSE 80
