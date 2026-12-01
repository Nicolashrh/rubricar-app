package cl.duoc.ecoreporte.data.remote

import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import java.util.concurrent.TimeUnit

/**
 * Cliente del microservicio actas-service (Spring Boot).
 * Cada función corresponde a un endpoint de ActaController.
 * "suspend" permite llamarlas dentro de una corrutina sin bloquear la pantalla.
 */
interface ActasApi {

    @GET("actas")
    suspend fun listar(): List<Acta>

    @GET("actas/{id}")
    suspend fun obtener(@Path("id") id: Long): Acta

    // @Body convierte el objeto Acta en el cuerpo JSON de la petición.
    @POST("actas")
    suspend fun crear(@Body acta: Acta): Acta

    @PUT("actas/{id}")
    suspend fun actualizar(@Path("id") id: Long, @Body acta: Acta): Acta

    // El microservicio responde 204 (sin cuerpo), por eso Response<Unit>.
    @DELETE("actas/{id}")
    suspend fun eliminar(@Path("id") id: Long): Response<Unit>
}

object ActasClient {

    // 10.0.2.2 es el "localhost" del computador visto desde el EMULADOR Android.
    // Celular físico por USB:  ejecutar "adb reverse tcp:8080 tcp:8080" y usar "http://localhost:8080/api/v1/"
    // Celular físico por WiFi: usar la IP del computador, por ejemplo "http://192.168.1.50:8080/api/v1/"
    private const val BASE_URL = "http://10.0.2.2:8080/api/v1/"

    private val okHttp = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttp)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val api: ActasApi = retrofit.create(ActasApi::class.java)
}
