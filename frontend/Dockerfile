# syntax=docker/dockerfile:1

# ---- Build: install dependencies and build the Nitro server ----
FROM node:24-slim AS build
WORKDIR /src

# Dependencies first, so this layer is cached until the lockfile changes.
# --ignore-scripts: the postinstall `nuxt prepare` needs the sources, and
# `nuxt build` below prepares the project anyway.
COPY package.json package-lock.json ./
RUN npm ci --ignore-scripts --no-audit --no-fund

COPY . .
RUN npm run build

# ---- Runtime: only the self-contained .output, non-root ----
FROM node:24-slim
ENV NODE_ENV=production \
    PORT=3000
WORKDIR /app
COPY --from=build --chown=node:node /src/.output ./.output
USER node

# NUXT_API_BASE (the API's URL) is supplied at runtime.
EXPOSE 3000
CMD ["node", ".output/server/index.mjs"]
