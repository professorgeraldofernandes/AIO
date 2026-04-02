package br.com.dmakerlabs.aio.analog.transport

import br.com.dmakerlabs.aio.protocol.AnalogSample

interface HardwareTransport {
    suspend fun connect()
    suspend fun disconnect()
    suspend fun requestSample(): AnalogSample?
}
