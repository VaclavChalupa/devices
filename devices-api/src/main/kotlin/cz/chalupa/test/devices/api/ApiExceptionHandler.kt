package cz.chalupa.test.devices.api

import cz.chalupa.test.devices.api.device.UplinkDeviceDoesNotExistException
import org.springframework.dao.DuplicateKeyException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ControllerAdvice
import org.springframework.web.bind.annotation.ExceptionHandler

@ControllerAdvice
class ApiExceptionHandler {

    @ExceptionHandler(DuplicateKeyException::class)
    fun handleDuplicateKey(ex: DuplicateKeyException): ResponseEntity<Void> {
        return ResponseEntity.status(HttpStatus.CONFLICT).build()
    }

    @ExceptionHandler(UplinkDeviceDoesNotExistException::class)
    fun handleDuplicateKey(ex: UplinkDeviceDoesNotExistException): ResponseEntity<Void> {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).build()
    }

}
