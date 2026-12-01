package cl.duoc.ecoreporte.data.remote

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import java.util.concurrent.TimeUnit

/**
 * Define QUÉ peticiones HTTP hacemos. Retrofit genera la implementación.
 * "suspend" permite llamarla dentro de una corrutina sin bloquear la pantalla.
 */
interface FeriadosApi {

    // GET https://date.nager.at/api/v3/PublicHolidays/{anio}/{pais}
    @GET("PublicHolidays/{anio}/{pais}")
    suspend fun obtenerFeriados(
        @Path("anio") anio: Int,
        @Path("pais") pais: String
    ): List<Feriado>
}

/**
 * Define CÓMO nos conectamos: dirección base, tiempos de espera y conversión JSON.
 * Es un "object" (único en toda la app) para reutilizar la misma conexión.
 */
object RetrofitClient {

    // Debe terminar en "/" o Retrofit lanza un error al construirse.
    private const val BASE_URL = "https://date.nager.at/api/v3/"

    // Si no hay respuesta en 10 s, falla en vez de dejar la pantalla cargando para siempre.
    private val okHttp = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttp)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val feriadosApi: FeriadosApi = retrofit.create(FeriadosApi::class.java)
}
