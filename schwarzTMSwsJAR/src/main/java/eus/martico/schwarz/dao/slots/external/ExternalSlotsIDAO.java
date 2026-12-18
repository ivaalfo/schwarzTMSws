package eus.martico.schwarz.dao.slots.external;

import java.util.List;
import java.util.Map;

import eus.martico.schwarz.dao.slots.internal.InternalSlotsDAOException;
import eus.martico.schwarz.model.dto.SlotReqExternDTO;


/**
 * 
 * @author Martico S.L. :: ialfonso
 * @version 1.0
 * @see https://www.martico.es/
 *
 */
public interface ExternalSlotsIDAO {
	
	
	/**
	 * @param _rdc
	 * @param _orderNumber
	 * 
	 * @return boolean
	 * @throws ExternalSlotsDAOException
	 */
	boolean existenDestinosDisponibles(String _rdc, String _orderNumber) throws ExternalSlotsDAOException;
	
	
	/**
	 * @param _orderNumber
	 * 
	 * @return
	 * @throws ExternalSlotsDAOException
	 */
	Map<String, Object> obtenerDatosValidacionPedido(String _orderNumber) throws ExternalSlotsDAOException;
	
	
    /**
     * @param _rdc
	 * @param _dateFrom
	 * @param _dateTo
	 * 
	 * @return List<SlotSummaryDTO>
	 * @throws InternalSlotsDAOException
	 */
	List<SlotReqExternDTO> getAllFreeTimeSlots(String _rdc, String _dateFrom, String _dateTo) 
			throws ExternalSlotsDAOException;
	

	/**
	 * @param _rdc
	 * @param _orderNumber
	 * 
	 * @return Map<String, Object> <dodoky, doalky>
	 * @throws ExternalSlotsDAOException
	 */
	Map<String, Object> buscarSemanaAlmacenKey(String _rdc, String _orderNumber) 
			throws ExternalSlotsDAOException;


	/**
	 * @param _ocorky
	 * @param _deliveryDate
	 * @param _deliveryTime
	 * @param _togId
	 * @param _dodoky
	 * 
	 * @return int
	 * @throws ExternalSlotsDAOException
	 */
	int actualizarLddese(long _ocorky, String _deliveryDate, String _deliveryTime, int _togId, long _dodoky)
			throws ExternalSlotsDAOException;


	/**
	 * @param _deliveryDate
	 * @param _doalky
	 * @param _togId
	 * @param _deliveryTime
	 * @param _rdc
	 * 
	 * @return Long reservationId
	 * @throws ExternalSlotsDAOException
	 */
	Long buscarSuuskyDisponible(String _deliveryDate, long _doalky, int _togId, String _deliveryTime, String _rdc)
			throws ExternalSlotsDAOException;


	/**
	 * @param _ocorky
	 * @param _dodoky
	 * @param _suusky
	 * 
	 * @return int
	 * @throws ExternalSlotsDAOException
	 */
	int actualizarLdseus(long _ocorky, long _dodoky, long _suusky) 
			throws ExternalSlotsDAOException;

}
