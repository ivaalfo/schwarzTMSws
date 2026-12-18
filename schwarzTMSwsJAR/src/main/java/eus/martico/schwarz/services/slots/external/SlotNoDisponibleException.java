package eus.martico.schwarz.services.slots.external;

import eus.martico.schwarz.services.MyServiceException;

/**
 * 
 * @author Martico S.L. :: ialfonso
 * @version 1.0
 * @see https://www.martico.es/
 *
 */
public class SlotNoDisponibleException extends MyServiceException {

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;

	public SlotNoDisponibleException(String _msgError) {
		super(_msgError);
	}

	public SlotNoDisponibleException(String _string, Exception _ex) {
		super(_ex);
	}

	public SlotNoDisponibleException(String _codigoError, String _msgError) {
		super(_codigoError, _msgError);
	}
}
