# Semantic Movie Recommender

A semantic movie recommendation API built with **Spring Boot** and **Spring AI**. Movie descriptions are turned into vector embeddings with Ollama's `nomic-embed-text` model, and movies are recommended by **similarity of meaning** rather than keyword matches.

For example, searching for *"astronauts lost in space"* finds *Interstellar*, *Gravity* and *The Martian*, even though none of their descriptions contain that exact phrase.

Everything runs locally: no API keys and no cloud services.

## How it works

1. **On startup**, the app loads the movies in `src/main/resources/movies.json` and converts each description into an embedding: a list of numbers that captures its meaning.
2. **For a search**, your query is converted into an embedding the same way.
3. The app compares the query against every movie using **cosine similarity** and returns the **top 3** closest matches.

```
query ──► nomic-embed-text ──► query vector ─┐
                                             ├─► cosine similarity ──► top 3 movies
movies.json ──► nomic-embed-text ──► vectors ┘
```

## Tech stack

- Java 21
- Spring Boot 4
- Spring AI 2 (Ollama integration)
- Ollama with the `nomic-embed-text` embedding model
- Docker Compose (to run Ollama)
- Maven

## Getting started

### Prerequisites

- Java 21+
- Maven
- Docker

### 1. Start Ollama

```bash
docker compose up -d
```

This runs Ollama on `http://localhost:11434`.

### 2. Run the app

```bash
mvn spring-boot:run
```

The app pulls the `nomic-embed-text` model automatically the first time it starts, which can take a minute. If you'd rather pull it yourself first:

```bash
docker exec -it ollama ollama pull nomic-embed-text
```

When it's ready, the log shows:

```
30 movies loaded with embeddings
```

The API runs on `http://localhost:8080`.

## API endpoints

### Search by description

```
GET /movies/search?query={text}
```

Returns the 3 movies whose descriptions are closest in meaning to your query.

```bash
curl "http://localhost:8080/movies/search?query=astronauts%20lost%20in%20space"
```

Example response:

```json
[
  {
    "title": "Gravity",
    "description": "An astronaut stranded in space struggles to survive and return safely to Earth.",
    "match": 0.82
  },
  ...
]
```

`match` is the cosine similarity score. Higher means more similar.

### Find similar movies

```
GET /movies/{title}/similar
```

Returns the 3 movies most similar to the given movie (the title is case-insensitive).

```bash
curl "http://localhost:8080/movies/Interstellar/similar"
```

## Adding your own movies

Add entries to `src/main/resources/movies.json`:

```json
{
  "title": "Your Movie",
  "description": "A short description of the plot."
}
```

Restart the app, and the new movies are embedded on startup.

## Project structure

```
src/main/java/com/movie/recommendation/
├── DemoApplication.java      # Spring Boot entry point
├── MovieController.java      # REST endpoints
├── MovieService.java         # Embedding, similarity and ranking logic
└── model/
    ├── Movie.java            # Movie with its embedding vector
    ├── MovieData.java        # Movie as read from movies.json
    └── MovieDataMatch.java   # Search result with match score
```
