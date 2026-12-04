# syntax=docker/dockerfile:1

# Builds the frontend image from source. REVISION is the version embedded in the app
# (see RELEASE.md). Runtime settings are applied when the container starts, from
# environment variables (src/assets/env.template.js), so one image serves any environment.
#
# Adaptación GIZ — sabores por institución: --build-arg FLAVOR=<anacafe|agexport|fedecovera>. Todo lo que
# exista en branding/<FLAVOR>/src/ sobrescribe src/ antes de compilar (colores, logos, assets).
# Sin FLAVOR, o con uno sin personalización, compila el tema por defecto de INATrace.

FROM node:26.13.1-alpine AS build
# git: one dependency (openapi-typescript-angular-generator) is installed from GitHub.
RUN apk add --no-cache git
WORKDIR /src
# Dependencies get their own layer, rebuilt only when the lock file changes, so the layer
# cache (local or CI) avoids downloading them on every build.
COPY package.json package-lock.json .npmrc ./
RUN npm ci --no-audit --no-fund
COPY . .
ARG FLAVOR=base
RUN if [ -d "branding/${FLAVOR}/src" ] && [ -n "$(ls -A branding/${FLAVOR}/src 2>/dev/null)" ]; then \
      find "branding/${FLAVOR}/src" -name '*.example' -prune -o -type f -print | while read -r f; do \
        dest="src/${f#branding/${FLAVOR}/src/}"; mkdir -p "$(dirname "$dest")"; cp "$f" "$dest"; \
        echo "  sabor ${FLAVOR}: $dest"; \
      done; \
    else echo "  sabor ${FLAVOR}: sin personalización, se usa el tema por defecto"; fi
ARG REVISION=dev
RUN printf "export const VERSION = '%s';\n" "$REVISION" > src/environments/version.ts \
 && npm run build:prod

# Runs as the unprivileged nginx user (uid 101), so it listens on 8080.
FROM nginxinc/nginx-unprivileged:1.30.5-alpine
ARG FLAVOR=base
LABEL org.inatrace.flavor="${FLAVOR}"
COPY nginx.conf /etc/nginx/nginx.conf
# Owned by nginx so env.js can be written at start.
COPY --from=build --chown=nginx:nginx /src/dist /app
EXPOSE 8080
CMD ["/bin/sh", "-c", "envsubst < /app/assets/env.template.js > /app/assets/env.js && exec nginx -g 'daemon off;'"]
