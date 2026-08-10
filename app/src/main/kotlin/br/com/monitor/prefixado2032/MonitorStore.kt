
package br.com.monitor.prefixado2032

object MonitorStore {
    private var state = MonitorState()
    suspend fun load(): MonitorState = state
    suspend fun save(value: MonitorState) { state = value }
}
