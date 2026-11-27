package tn.isetrades.isetcare.network;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/** Client Retrofit vers le backend Spring Boot. Ajoute le token JWT à chaque requête. */
public final class ApiClient {

    /**
     * 10.0.2.2 = le PC vu depuis l'émulateur (serveur Spring Boot local + PostgreSQL).
     * Sur un vrai téléphone : l'adresse IP du PC sur le même Wi-Fi (ex. http://192.168.1.20:8081/),
     * modifiable sur l'écran de connexion.
     */
    public static final String DEFAULT_URL = "http://10.0.2.2:8081/";

    private static IsetCareApi api;
    private static String baseUrl;
    private static volatile String token;

    private ApiClient() {
    }

    public static void setToken(String t) {
        token = t;
    }

    public static synchronized IsetCareApi get(String url) {
        String u = normaliser(url);
        if (api == null || !u.equals(baseUrl)) {
            OkHttpClient client = new OkHttpClient.Builder()
                    .connectTimeout(10, TimeUnit.SECONDS)
                    .readTimeout(30, TimeUnit.SECONDS)
                    .addInterceptor(chain -> {
                        Request.Builder b = chain.request().newBuilder();
                        String t = token;
                        if (t != null && !t.isEmpty()) b.header("Authorization", "Bearer " + t);
                        return chain.proceed(b.build());
                    })
                    .build();
            api = new Retrofit.Builder()
                    .baseUrl(u)
                    .client(client)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build()
                    .create(IsetCareApi.class);
            baseUrl = u;
        }
        return api;
    }

    /** Ajoute http:// et le / final si l'utilisateur les a oubliés. */
    public static String normaliser(String url) {
        String u = url == null || url.trim().isEmpty() ? DEFAULT_URL : url.trim();
        if (!u.startsWith("http://") && !u.startsWith("https://")) u = "http://" + u;
        if (!u.endsWith("/")) u = u + "/";
        return u;
    }
}
