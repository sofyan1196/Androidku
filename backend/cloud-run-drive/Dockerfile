FROM node:20-slim

WORKDIR /usr/src/app
COPY package*.json ./
RUN npm ci --omit=dev || npm install --omit=dev
COPY tsconfig.json ./
COPY src ./src
RUN npx tsc

ENV PORT=8080
EXPOSE 8080
CMD ["node", "dist/index.js"]
