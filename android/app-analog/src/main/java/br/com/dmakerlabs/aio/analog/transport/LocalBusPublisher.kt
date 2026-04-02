package br.com.dmakerlabs.aio.analog.transport

import br.com.dmakerlabs.aio.protocol.AnalogSample

interface LocalBusPublisher {
    suspend fun publish(sample: AnalogSample)
    suspend fun latest(): AnalogSample?
}
