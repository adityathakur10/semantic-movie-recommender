package com.movie.recommendation;

import com.movie.recommendation.model.Movie;
import com.movie.recommendation.model.MovieData;
import com.movie.recommendation.model.MovieDataMatch;
import jakarta.annotation.PostConstruct;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
public class MovieService {
    private final EmbeddingModel embeddingModel;
    private final JsonMapper jsonMapper;

    private final List<Movie>moviesEmbeddings=new ArrayList<>();

    public MovieService(EmbeddingModel embeddingModel, JsonMapper jsonMapper) {
        this.embeddingModel = embeddingModel;
        this.jsonMapper = jsonMapper;
    }

    @PostConstruct
    public void initializeMovies()throws IOException{
        ClassPathResource resource=new ClassPathResource("movies.json");
        InputStream stream=resource.getInputStream();

        List<MovieData> movieDataList=jsonMapper.readValue(
                stream,new TypeReference<List<MovieData>>() {}
        );

        for(MovieData movieData:movieDataList){
            float[] embeddings=embeddingModel.embed(movieData.getDescription());
            Movie movie=new Movie(
                    movieData.getTitle(),
                    movieData.getDescription(),
                    embeddings
            );
            moviesEmbeddings.add(movie);
        }
        stream.close();
        System.out.println(moviesEmbeddings.size() + " movies loaded with embeddings");
    }

    public List<MovieDataMatch> search(String query){
        float[] userQueryEmbedding=embeddingModel.embed(query);
        List<MovieDataMatch>matchList=new ArrayList<>();

        for(Movie movie:moviesEmbeddings){
            double similarity=cosineSimilarity(userQueryEmbedding,movie.getEmbeddings());
            MovieDataMatch movieDataMatch=new MovieDataMatch(
                    movie.getTitle(),
                    movie.getDescription(),
                    similarity
            );
            matchList.add(movieDataMatch);
        }
        sortBySimilarity(matchList);
        return topKMatches(matchList,3);
    }

    public List<MovieDataMatch> similarMovies(String title) {
        Movie selectedMovie = findMovie(title);
        List<MovieDataMatch> matches = new ArrayList<>();

        for (Movie movie : moviesEmbeddings) {
            if (movie.getTitle().equalsIgnoreCase(title)) {
                continue;
            }

            double similarity = cosineSimilarity(
                    selectedMovie.getEmbeddings(),
                    movie.getEmbeddings());

            MovieDataMatch match = new MovieDataMatch(
                    movie.getTitle(),
                    movie.getDescription(),
                    similarity);

            matches.add(match);
        }
        sortBySimilarity(matches);
        return topKMatches(matches, 3);
    }
    private Movie findMovie(String title) {
        for (Movie movie : moviesEmbeddings) {
            if (movie.getTitle().equalsIgnoreCase(title)) {
                return movie;
            }
        }

        throw new IllegalArgumentException(
                "Movie not found: " + title
        );
    }

    private double cosineSimilarity(float[]a,float[] b){
        double dotProduct=0.0;
        double normA=0.0;
        double normB=0.0;

        for(int i=0;i<a.length;i++){
            dotProduct+=(a[i]*b[i]);
            normA+=(a[i]*a[i]);
            normB+=(b[i]*b[i]);
        }
        if(normA==0 || normB==0)
            return 0.0;

        return dotProduct / (Math.sqrt(normA)*Math.sqrt(normB));
    }

    private void sortBySimilarity(List<MovieDataMatch>matchList){
        Collections.sort(matchList,
                (first,second)->Double.compare(
                        second.getMatch(),
                        first.getMatch()
                ));
    }

    private List<MovieDataMatch>topKMatches(List<MovieDataMatch>matchList,int k){
        List<MovieDataMatch>topK=new ArrayList<>();

        int limit =Math.min(k,matchList.size());
        for(int i=0;i<limit;i++){
            topK.add(matchList.get(i));
        }
        return topK;
    }

}
