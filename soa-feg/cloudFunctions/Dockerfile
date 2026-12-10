# FaaS: runs the computeSum Firebase Cloud Function locally in the Firebase emulator.
# "demo-*" project ids need no Google account / credentials.
# Function URL: http://localhost:5001/demo-soa/us-central1/computeSum
FROM node:20-slim

RUN npm install -g firebase-tools@13

WORKDIR /app
COPY functions/package.json functions/
RUN cd functions && npm install --omit=dev

COPY . .

EXPOSE 5001
CMD ["firebase", "emulators:start", "--only", "functions", "--project", "demo-soa"]
