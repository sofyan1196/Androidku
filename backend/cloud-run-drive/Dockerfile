FROM node:20-slim

WORKDIR /usr/src/app

COPY package*.json ./
RUN npm install
COPY tsconfig.json ./
COPY src ./src
RUN npx tsc && npm prune --omit=dev

ENV PORT=7860
EXPOSE 7860

CMD ["node", "dist/index.js"]
