# INATrace frontend — Angular 10 sobre Node 14 (aislado) + nginx que proxya /api.
#
# Sabores por institución: se pasa --build-arg FLAVOR=<anacafe|agexport>. Todo lo que exista en
# branding/<FLAVOR>/src/ sobrescribe src/ antes de compilar (colores, logos, assets).
# Sin FLAVOR, o con uno sin personalización, compila el tema por defecto de INATrace.
FROM node:14-alpine AS build-stage
ARG FLAVOR=base
RUN apk add --update git
WORKDIR /app
ENV NODE_OPTIONS=--max_old_space_size=4096
COPY package*.json ./
RUN npm install
COPY . .
RUN if [ -d "branding/${FLAVOR}/src" ] && [ -n "$(ls -A branding/${FLAVOR}/src 2>/dev/null)" ]; then \
      find "branding/${FLAVOR}/src" -name '*.example' -prune -o -type f -print | while read -r f; do \
        dest="src/${f#branding/${FLAVOR}/src/}"; mkdir -p "$(dirname "$dest")"; cp "$f" "$dest"; \
        echo "  sabor ${FLAVOR}: $dest"; \
      done; \
    else echo "  sabor ${FLAVOR}: sin personalización, se usa el tema por defecto"; fi
RUN npm run build:prod

FROM nginx:stable-alpine AS production-stage
ARG FLAVOR=base
LABEL org.inatrace.flavor="${FLAVOR}"
RUN mkdir /app
COPY --from=build-stage /app/dist /app
COPY nginx.conf /etc/nginx/nginx.conf
CMD ["/bin/sh", "-c", "envsubst < /app/assets/env.template.js > /app/assets/env.js && exec nginx -g 'daemon off;'"]
