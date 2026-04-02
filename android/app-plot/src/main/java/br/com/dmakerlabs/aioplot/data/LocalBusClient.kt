package br.com.dmakerlabs.aioplot.data

import br.com.dmakerlabs.aio.protocol.AnalogSample

interface LocalBusClient {
    suspend fun latest(): AnalogSample?
}
