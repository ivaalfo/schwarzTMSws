package eus.martico.schwarz.services.slots.external;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import eus.martico.schwarz.dao.slots.booking.BookingSlotsDAOException;
import eus.martico.schwarz.dao.slots.booking.BookingSlotsIDAO;
import eus.martico.schwarz.dao.slots.external.ExternalSlotsDAOException;
import eus.martico.schwarz.dao.slots.external.ExternalSlotsIDAO;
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
@Service(value = "ExternalSlotsIService")
public class ExternalSlotsServiceImp implements ExternalSlotsIService {
	
	@Autowired 
    private ExternalSlotsIDAO externalSlotsDAO;
	
	@Autowired 
    private BookingSlotsIDAO bookingSlotsDAO;
	
	
	
	@Override
	public boolean existenDestinosDisponibles(String rdc, String orderNumber) throws ExternalSlotsServiceException {
	    try {
	        return externalSlotsDAO.existenDestinosDisponibles(rdc, orderNumber);
	    } catch (ExternalSlotsDAOException e) {
	        throw new ExternalSlotsServiceException(e.getMessage());
	    }
	}
	
	@Override
	public Map<String, Object> obtenerDatosValidacionPedido(String orderNumber) throws ExternalSlotsServiceException {
	    try {
	        return externalSlotsDAO.obtenerDatosValidacionPedido(orderNumber);
	    } catch (ExternalSlotsDAOException e) {
	        throw new ExternalSlotsServiceException(e.getMessage());
	    }
	}
	
	@Override
	public List<SlotReqExternDTO> buscarTodosSlotsLibres(String _codigoAlmacen, String _fechaDesde, String _fechaHasta) 
			throws ExternalSlotsServiceException {
		try {
			List<SlotReqExternDTO> listaLibres = externalSlotsDAO.getAllFreeTimeSlots(_codigoAlmacen, _fechaDesde, _fechaHasta);
		    return listaLibres; 
		} catch (ExternalSlotsDAOException e) {
			throw new ExternalSlotsServiceException(e.getMessage());
		}
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public Long reservarSlotExterno(String rdc, String orderNumber, String deliveryDate, String deliveryTime, int togId, long ocorky) 
	        throws ExternalSlotsServiceException, SlotNoDisponibleException {
	    try {
	        //PASO A: Buscar DODOKY y DOALKY en LDDESE
	        Map<String, Object> semanaAlmacenKey = externalSlotsDAO.buscarSemanaAlmacenKey(rdc, orderNumber);
	        if (semanaAlmacenKey == null) {
	            return null;	//No existe semana key para ese pedido/almacén
	        }
	        long dodoky = (Long) semanaAlmacenKey.get("dodoky");
	        long doalky = (Long) semanaAlmacenKey.get("doalky");

	        //PASO B: Actualizar LDDESE
	        int filasLddese = externalSlotsDAO.actualizarLddese(ocorky, deliveryDate, deliveryTime, togId, dodoky);
	        if (filasLddese == 0) {
	            throw new ExternalSlotsServiceException("No se pudo actualizar LDDESE para el dodoky =" + dodoky);
	        }

	        //PASO C: Buscar el SUUSKY libre en LDSEUS
	        Long suusky = externalSlotsDAO.buscarSuuskyDisponible(deliveryDate, doalky, togId, deliveryTime, rdc);
	        if (suusky == null) {
	            //Al lanzar excepción, @Transactional hace ROLLBACK automático del UPDATE de LDDESE (Paso B)
	            throw new SlotNoDisponibleException("El slot solicitado ya no está disponible o es inválido");
	        }

	        //PASO D: Actualizar LDSEUS
	        int filasLdseus = externalSlotsDAO.actualizarLdseus(ocorky, dodoky, suusky);
	        if (filasLdseus == 0) {
	            throw new SlotNoDisponibleException("No se pudo bloquear el slot en LDSEUS para el suusky =" + suusky);
	        }

	        //Devolvemos el reservationId como Long
	        return suusky;

	    } catch (SlotNoDisponibleException e) {
	        //Propagamos para que el Controller devuelva Result 30 (pero habiendo hecho rollback)
	        throw e;
	    } catch (ExternalSlotsDAOException e) {
	        throw new ExternalSlotsServiceException(e.getMessage());
	    }
	}
	
	@Override 
	@Transactional(rollbackFor = Exception.class)
	public TSBookResponseDTO confirmarReservaSlotExterna(TSBookDTO _requestData) 
	        throws ExternalSlotsServiceException {
	    try {
	        String rdc = _requestData.getRecipientRDC();
	        String orderNo = _requestData.getOrderNumber();
	        String reqDeliveryDate = _requestData.getRequestedDeliveryDate();
	        Long reserveID = _requestData.getReservationId();

	        // 1. Recuperamos el suorky de la reserva previa (debe existir y estar en estado '10')
	        Long suorky = bookingSlotsDAO.getReservedSuorky(rdc, reqDeliveryDate, reserveID);
	        if (suorky == null || suorky <= 0) {
	            return null; // El controller devolverá el JSON de error 30 ("Already taken or invalid")
	        }

	        // 2. Ejecutamos los 3 UPDATES dentro de la misma transacción usando suorky
	        bookingSlotsDAO.updateLdorca(_requestData, suorky);
	        bookingSlotsDAO.updateLddese(_requestData, suorky);
	        bookingSlotsDAO.updateLdseus(_requestData);

	        // 3. Recuperamos el DTO de respuesta
	        TSBookResponseDTO datosReserva = bookingSlotsDAO.getSlotBookInfo(rdc, orderNo, reserveID);

	        return datosReserva;
	        
	    } catch (BookingSlotsDAOException e) {
	        throw new ExternalSlotsServiceException(e.getMessage(), e);
	    }
	}
}
