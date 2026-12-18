package eus.martico.schwarz.services.slots.external;

import java.util.List;
import java.util.Map;

import eus.martico.schwarz.model.dto.SlotReqExternDTO;
import eus.martico.schwarz.model.dto.TSBookDTO;
import eus.martico.schwarz.model.dto.TSBookResponseDTO;

/**
 * 
 * @author Martico S.L. :: ialfonso
 * @version 1.0
 * @see https://www.martico.es/
 *
 */
public interface ExternalSlotsIService {
	
	
	/**
	 * @param _rdc
	 * @param _orderNumber
	 * 
	 * @return boolean
	 * @throws ExternalSlotsServiceException
	 */
	boolean existenDestinosDisponibles(String _rdc, String _orderNumber) throws ExternalSlotsServiceException;
	
	
	/**
	 * @param _orderNumber
	 * 
	 * @return
	 * @throws ExternalSlotsServiceException
	 */
	Map<String, Object> obtenerDatosValidacionPedido(String _orderNumber) 
			throws ExternalSlotsServiceException;


	/**
	 * @param _codigoAlmacen
	 * @param _fechaDesde
	 * @param _fechaHasta
	 * 
	 * @return List<SlotDTO>
	 * @throws ExternalSlotsServiceException
	 */
	List<SlotReqExternDTO> buscarTodosSlotsLibres(String _codigoAlmacen, String _fechaDesde, String _fechaHasta)
			throws ExternalSlotsServiceException;

	/**
	 * 
	 * @param _rdc
	 * @param _orderNumber
	 * @param _deliveryDate
	 * @param _deliveryTime
	 * @param _togId
	 * @param _ocorky
	 * 
	 * @return Long reservationId
	 * @throws ExternalSlotsServiceException
	 * @throws SlotNoDisponibleException 
	 */
	Long reservarSlotExterno(String _rdc, String _orderNumber, String _deliveryDate, String _deliveryTime, int _togId,
			long _ocorky) throws ExternalSlotsServiceException, SlotNoDisponibleException;

	/**
	 * @param _requestData
	 * @param _isInterno
	 * 
	 * @return TSBookResponseDTO
	 * @throws ExternalSlotsServiceException 
	 */
	TSBookResponseDTO confirmarReservaSlotExterna(TSBookDTO _requestData)
			throws ExternalSlotsServiceException;

}
