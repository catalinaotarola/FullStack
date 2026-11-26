package cl.gasexpress.seguridad.exception;

import cl.gasexpress.common.exception.ApiErrors;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ResponseBody;

/** GlobalExceptionHandler: @ControllerAdvice que aplica los manejadores de ApiErrors a todos los controladores de este servicio. */
@ControllerAdvice
@ResponseBody
public class GlobalExceptionHandler extends ApiErrors {}
