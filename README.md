🎥 Spring Boot Live Streaming & VOD Backend

A lightweight, asynchronous Video-on-Demand (VOD) and streaming backend built with Java and Spring Boot.

Instead of serving massive MP4 files over HTTP (which causes terrible buffering), this app takes raw video uploads, offloads them to a background worker, and uses FFmpeg to slice them into highly optimized HLS (HTTP Live Streaming) chunks (.m3u8 and .ts files). The chunks are stored in MinIO (S3-compatible storage) and are immediately ready for seamless frontend playback.

🛠️ Tech Stack

Framework: Java 17+ / Spring Boot 3.x

Database: PostgreSQL (tracks video metadata and processing state)

Storage: MinIO (Local S3-compatible object storage)

Media Processing: FFmpeg (orchestrated via Jaffree)

📋 Prerequisites

Before you start, make sure you have the following installed on your machine:

Java 17 or higher

Docker & Docker Compose (for spinning up Postgres and MinIO)

FFmpeg: This is critical! The Java wrapper (Jaffree) requires the actual ffmpeg binary to be installed and available in your system's PATH.

Mac: brew install ffmpeg

Ubuntu/Debian: sudo apt install ffmpeg

Windows: Download from the official site and add to Environment Variables.

🚀 Quick Start

1. Spin up the infrastructure
   Start the PostgreSQL and MinIO containers in the background:

docker-compose up -d


(Note: MinIO is available at http://localhost:9001 with credentials minio_admin / minio_password if you want to watch the chunks appear in real-time).

2. Start the Spring Boot Application

./mvnw clean spring-boot:run


(On startup, the app will automatically connect to MinIO, create a videos bucket, and apply a public-read policy so your frontend player doesn't get CORS or 403 errors).

🔌 API Usage

1. Upload a Video

Send a multipart/form-data request with a title and your video file.

curl -X POST http://localhost:8080/api/videos/upload \
-F "title=My Awesome Stream" \
-F "file=@/path/to/your/local/video.mp4"


Response (202 Accepted):
You'll immediately get a response back with a PENDING or PROCESSING status and a UUID. The heavy lifting (FFmpeg chunking) happens in a background thread so your client isn't left hanging.

2. Poll for Status & Playback URL

Use the UUID from the upload response to check if the video is ready.

curl http://localhost:8080/api/videos/{uuid}


Response (200 OK):

{
"id": "123e4567-e89b-12d3-a456-426614174000",
"title": "My Awesome Stream",
"status": "COMPLETED",
"playUrl": "http://localhost:9000/videos/videos/123e4567.../master.m3u8",
"createdAt": "2026-06-27T10:00:00Z"
}


Once the status is COMPLETED, you can pass that playUrl into any HLS-compatible frontend player (like Video.js, hls.js, or ExoPlayer) and it will start streaming adaptively!

🧠 How the Pipeline Works

Ingest: Controller accepts the MP4 and writes it to temporary local disk to avoid JVM memory crashes.

Database: An initial record is saved to Postgres (status: PENDING).

Archive: The raw MP4 is pushed to a /raw folder in MinIO for safekeeping.

Async Transcode: The @Async worker takes over, spins up FFmpeg, and slices the video into 6-second .ts segments.

Publish: The chunks and the master .m3u8 manifest are pushed to MinIO. The DB is updated to COMPLETED and temporary disk files are wiped.

⚠️ Troubleshooting

java.io.IOException: Cannot run program "ffmpeg": You don't have FFmpeg installed on your OS, or it's not in your system's PATH.

Out of Memory on Upload: By default, Spring handles large files well, but if you are uploading massive 4K files, ensure you've configured spring.servlet.multipart.max-file-size in application.properties.