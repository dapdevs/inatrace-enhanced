# Build local Fase 3 (GIZ): Angular 10 sobre Node 14 (aislado) + nginx que proxya /api.
FROM node:14-alpine AS build-stage
RUN apk add --update git
WORKDIR /app
ENV NODE_OPTIONS=--max_old_space_size=4096
COPY package*.json ./
RUN npm install
COPY . .
RUN npm run build:prod

FROM nginx:stable-alpine AS production-stage
RUN mkdir /app
COPY --from=build-stage /app/dist /app
# nginx propio con proxy a /api (el del repo solo sirve la SPA)
COPY nginx.conf /etc/nginx/nginx.conf
CMD ["/bin/sh", "-c", "envsubst < /app/assets/env.template.js > /app/assets/env.js && exec nginx -g 'daemon off;'"]
