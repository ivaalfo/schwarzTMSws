package eus.martico.schwarz.utils;

import org.springframework.http.ResponseEntity;

/**
 * 
 * @author ialfonso :: Martico S.L.
 * @version 1.0
 * @see https://www.martico.es/
 *
 */
public class ValidacionPreviaUtils {

	public final Long ocorky;
	public final ResponseEntity<Object> errorResponse;

	public ValidacionPreviaUtils(Long ocorky) {
		this.ocorky = ocorky;
		this.errorResponse = null;
	}

	public ValidacionPreviaUtils(ResponseEntity<Object> errorResponse) {
		this.ocorky = null;
		this.errorResponse = errorResponse;
	}

	public boolean hasError() {
		return errorResponse != null;
	}
	
}
