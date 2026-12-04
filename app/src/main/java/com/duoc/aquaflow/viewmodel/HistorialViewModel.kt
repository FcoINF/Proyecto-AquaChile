package com.duoc.aquaflow.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.duoc.aquaflow.data.repository.ConsultaAperturas
import com.duoc.aquaflow.domain.CategoriaHistorial
import com.duoc.aquaflow.domain.HistorialFiltro
import com.duoc.aquaflow.model.EstadoFaena
import com.duoc.aquaflow.model.BuzosEjemplo
import com.duoc.aquaflow.model.EstadoDiarioBuzo
import com.duoc.aquaflow.model.HistorialItem
import com.duoc.aquaflow.model.Usuario
import com.duoc.aquaflow.model.aHistorialItem
import com.duoc.aquaflow.model.calcularEstadoDiarioBuzo
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class HistorialUiState(
    val cargando: Boolean = true,
    val error: String? = null,
    val total: Int = 0,
    val tiempoFondoMinutos: Int = 0,
    val alertasVelocidad: Int = 0,
    val buzosActivos: Int = 0,
    val cerradas: Int = 0,
    val porIniciar: Int = 0,
    val observadas: Int = 0,
    val rechazadas: Int = 0,
    val enCurso: Int = 0,
    val filtro: HistorialFiltro = HistorialFiltro(),
    val faenas: List<HistorialItem> = emptyList(),
    val todasFaenas: List<HistorialItem> = emptyList(),
    val buzos: List<EstadoDiarioBuzo> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class HistorialViewModel(consulta: ConsultaAperturas, usuario: Usuario) : ViewModel() {
    private val filtro = MutableStateFlow(HistorialFiltro())
    private val intentos = MutableStateFlow(0)

    // Room emite de nuevo cuando cambia una apertura guardada.
    private val datos = intentos.flatMapLatest {
        consulta.observarFaenas(usuario).map { lista ->
            val items = lista.map { it.aHistorialItem() }
            val hoy = SimpleDateFormat("dd/MM/yyyy", Locale.ROOT).format(Date())
            HistorialUiState(
                cargando = false,
                total = items.size,
                tiempoFondoMinutos = lista.sumOf { it.cierre?.mediciones?.tiempoFondoMinutos ?: 0 },
                alertasVelocidad = items.sumOf { it.alertasVelocidad.size },
                buzosActivos = items.filter { it.estado == EstadoFaena.EN_EJECUCION }.map { it.buzoAsignado }.filter(String::isNotBlank).distinct().size,
                cerradas = items.count { it.estado == EstadoFaena.CERRADA },
                porIniciar = items.count { it.estado == EstadoFaena.AUTORIZADA },
                observadas = items.count { it.estado == EstadoFaena.PRECHEQUEO && it.resultado == com.duoc.aquaflow.model.ResultadoFaena.OBSERVADO },
                rechazadas = items.count { it.estado == EstadoFaena.RECHAZADA },
                enCurso = items.count { it.estado == EstadoFaena.EN_EJECUCION },
                faenas = items,
                todasFaenas = items,
                buzos = BuzosEjemplo.todos.map { buzo ->
                    calcularEstadoDiarioBuzo(buzo, hoy, lista)
                }
            )
        }.onStart { emit(HistorialUiState()) }
            .catch { emit(HistorialUiState(cargando = false, error = "No se pudo cargar el historial.")) }
    }

    val state = combine(datos, filtro) { datos, filtro ->
        datos.copy(filtro = filtro, faenas = filtro.aplicar(datos.faenas))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistorialUiState())

    fun onFecha(fecha: String) = filtro.update { it.copy(fecha = fecha.take(10)) }
    fun onTexto(texto: String) = filtro.update { it.copy(texto = texto.take(60)) }
    fun onEstado(estado: EstadoFaena?) = filtro.update { it.copy(estado = estado) }
    fun onCategoria(categoria: CategoriaHistorial) = filtro.update { it.copy(categoria = categoria, estado = null) }
    fun limpiar() { filtro.value = HistorialFiltro() }
    fun reintentar() { intentos.update { it + 1 } }
}