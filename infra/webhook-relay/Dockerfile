FROM node:22-alpine
ENV NODE_ENV=production
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci --omit=dev --ignore-scripts
USER node
ENTRYPOINT ["node", "node_modules/smee-client/bin/smee.js"]
