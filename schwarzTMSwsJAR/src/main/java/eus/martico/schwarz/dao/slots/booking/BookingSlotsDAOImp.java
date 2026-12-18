package eus.martico.schwarz.dao.slots.booking;

import java.util.List;

import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Repository;

import eus.martico.schwarz.dao.BaseGenDAO;
import eus.martico.schwarz.model.dto.SlotDTO;
import eus.martico.schwarz.model.dto.TSBookDTO;
import eus.martico.schwarz.model.dto.TSBookResponseDTO;


/**
 * 
 * @author Martico S.L. :: ialfonso
 * @version 1.0
 * @see https://www.martico.es/
 *
 */
@Repository("bookingSlotsDAO")
public class BookingSlotsDAOImp extends BaseGenDAO<SlotDTO> implements BookingSlotsIDAO {
	
	// A. Query de TSBook para recuperar los datos de confirmación final en UTC
	private static final String SQL_SELECT_BOOK_SLOT = 
	    "SELECT " +
	        "(SELECT TRIM(alalcl) FROM ldalma, ldalmx WHERE alalky = alxlky AND TRIM(alxcmp4) = ?) " +
	        "|| SUBSTR(?, 1, 7) || '-' || TRIM(CHAR(INT(sudoky))) AS reference, " +
	        "CHAR(sufech, ISO) AS fecha_inicio, " +
	        "SUBSTR(VARCHAR_FORMAT(TIMESTAMP(CHAR(sufech, ISO) || '-' || " +
	            "SUBSTR(ashors, (INT(sunuho) * 10) - 9, 2) || '.' || " +
	            "SUBSTR(ashors, (INT(sunuho) * 10) - 6, 2) || '.00.000000') - CURRENT TIMEZONE, 'HH24:MI:SS'), 1, 5) || ':00.000Z' AS hora_inicio, " +
	        "SUBSTR(VARCHAR_FORMAT(TIMESTAMP(CHAR(sufech, ISO) || '-' || " +
	            "SUBSTR(ashors, (INT(sunuho) * 10) - 4, 2) || '.' || " +
	            "SUBSTR(ashors, (INT(sunuho) * 10) - 1, 2) || '.00.000000') - CURRENT TIMEZONE, 'HH24:MI:SS'), 1, 5) || ':00.000Z' AS hora_fin, " +
	        "suusky AS reserva_id " +
	    "FROM ldseus, ldalse " +
	    "WHERE suusky = ? " +
	      "AND asasky = suasky";

	// B. Consulta previa: obtiene suorky si el slot existe para ese RDC/fecha y está en estado '15' (reservado)
	private static final String SQL_GET_RESERVED_SUORKY = 
	    "SELECT suorky " +
	    "FROM ldseus, ldalmx " +
	    "WHERE sualky = alxlky " +
	      "AND TRIM(alxcmp4) = ? " +
	      "AND sufech = ? " +
	      "AND suusky = ? " +
	      "AND suesta = '15' " +
	      "AND suorky > 0 " +
	    "FETCH FIRST 1 ROW ONLY";

	// B1. UPDATE: LDORCA
	private static final String SQL_UPDATE_BOOK_LDORCA = 
	    "UPDATE LDORCA SET " +
	        "ocmatr = ?, " +
	        "ocremo = ?, " +
	        "ocfeen = ?, " +
	        "octeen = ?, " +
	        "ocusca = 'TMS', " +
	        "ocfeca = CURRENT_TIMESTAMP " +
	    "WHERE ocorky = ?";

	// B2. UPDATE: LDDESE
	private static final String SQL_UPDATE_BOOK_LDDESE = 
	    "UPDATE LDDESE SET " +
	        "doesta = '15', " +
	        "dotsky = COALESCE((SELECT MIN(trtrky) FROM ldtras WHERE TRIM(trnif) = ? AND trtrky <> 0), 7333), " +
	        "domatr = ?, " +
	        "doremo = ?, " +
	        "dofeen = ?, " +
	        "doteen = ?, " +
	        "dousca = 'TMS', " +
	        "dofeca = CURRENT_TIMESTAMP " +
	    "WHERE doorky = ? " +
	      "AND doesta = '15'";

	// B3. UPDATE: LDSEUS
	private static final String SQL_UPDATE_BOOK_LDSEUS = 
	    "UPDATE LDSEUS SET " +
	        "suesta = '15', " +
	        "suusca = 'TMS', " +
	        "sufeca = CURRENT_TIMESTAMP " +
	    "WHERE suusky = ? " +
	      "AND suesta = '15'";
	
	
	
	@Override
	public Long getReservedSuorky(final String _rdc, final String _deliveryDate, final Long _reserveId) 
	        throws BookingSlotsDAOException {
	    try {
	        final String rdcLimpio = (_rdc != null) ? _rdc.trim() : "";
	        final java.sql.Date fechaEntregaSql = (_deliveryDate != null && !_deliveryDate.trim().isEmpty())
	                ? java.sql.Date.valueOf(_deliveryDate.trim())
	                : null;

	        if (fechaEntregaSql == null || _reserveId == null) {
	            return null;
	        }

	        List<Long> resultados = this.jdbcTemplate.query(
	            SQL_GET_RESERVED_SUORKY,
	            ps -> {
	                ps.setString(1, rdcLimpio);
	                ps.setDate(2, fechaEntregaSql);
	                ps.setLong(3, _reserveId);
	            },
	            (rs, rowNum) -> rs.getLong("suorky")
	        );

	        return resultados.isEmpty() ? null : resultados.get(0);

	    } catch (IllegalArgumentException e) {
	        throw new BookingSlotsDAOException("Formato de fecha inválido al comprobar reserva previa: " + _deliveryDate, e);
	    } catch (DataAccessException e) {
	        throw new BookingSlotsDAOException("Error recuperando suorky de reserva previa: " + e.getMessage(), e);
	    }
	}

	@Override
	public void updateLdorca(TSBookDTO _requestData, Long _suorky) throws BookingSlotsDAOException {
	    try {
	        String matricula = _requestData.getLicenseTruckPlate() != null ? _requestData.getLicenseTruckPlate().trim() : "";
	        String remolque = _requestData.getLicenseTrailerPlate() != null ? _requestData.getLicenseTrailerPlate().trim() : "";
	        java.sql.Date fechaDescarga = (_requestData.getUploadingDateDCT() != null && !_requestData.getUploadingDateDCT().trim().isEmpty())
	                ? java.sql.Date.valueOf(_requestData.getUploadingDateDCT().trim())
	                : null;
	        String obsDescarga = formatearObservacionDescarga(_requestData.getUploadingDCT(), _requestData.getUploadingTimeDCT());

	        int rowsLdorca = jdbcTemplate.update(SQL_UPDATE_BOOK_LDORCA, ps -> {
	            ps.setString(1, matricula);
	            ps.setString(2, remolque);
	            ps.setObject(3, fechaDescarga, java.sql.Types.DATE);
	            ps.setString(4, obsDescarga);
	            ps.setLong(5, _suorky);
	        });
	        
	        if (rowsLdorca == 0) {
	            throw new BookingSlotsDAOException("No existe registro en LDORCA para ocorky: " + _suorky);
	        }
	    } catch (DataAccessException ex) {
	        throw new BookingSlotsDAOException("Error actualizando LDORCA en booking: " + ex.getMessage(), ex);
	    }
	}

	@Override
	public void updateLddese(TSBookDTO _requestData, Long _suorky) throws BookingSlotsDAOException {
	    try {
	        String nif = _requestData.getTransporterNIF() != null ? _requestData.getTransporterNIF().trim() : "";
	        String matricula = _requestData.getLicenseTruckPlate() != null ? _requestData.getLicenseTruckPlate().trim() : "";
	        String remolque = _requestData.getLicenseTrailerPlate() != null ? _requestData.getLicenseTrailerPlate().trim() : "";
	        
	        java.sql.Date fechaDescarga = (_requestData.getUploadingDateDCT() != null && !_requestData.getUploadingDateDCT().trim().isEmpty())
	                ? java.sql.Date.valueOf(_requestData.getUploadingDateDCT().trim())
	                : null;
	        String obsDescarga = formatearObservacionDescarga(_requestData.getUploadingDCT(), _requestData.getUploadingTimeDCT());

	        int rowsLddese = jdbcTemplate.update(SQL_UPDATE_BOOK_LDDESE, ps -> {
	            ps.setString(1, nif);
	            ps.setString(2, matricula);
	            ps.setString(3, remolque);
	            ps.setObject(4, fechaDescarga, java.sql.Types.DATE);
	            ps.setString(5, obsDescarga);
	            ps.setLong(6, _suorky);
	        });
	        
	        if (rowsLddese == 0) {
	            throw new BookingSlotsDAOException("No existe expedición reservada (estado 10) en LDDESE para doorky: " + _suorky);
	        }
	    } catch (DataAccessException ex) {
	        throw new BookingSlotsDAOException("Error actualizando LDDESE en booking: " + ex.getMessage(), ex);
	    }
	}

	@Override
	public void updateLdseus(TSBookDTO _requestData) throws BookingSlotsDAOException {
	    try {
	        long reservationId = _requestData.getReservationId();

	        int rowsLdseus = jdbcTemplate.update(SQL_UPDATE_BOOK_LDSEUS, ps -> {
	            ps.setLong(1, reservationId);
	        });
	        
	        if (rowsLdseus == 0) {
	            throw new BookingSlotsDAOException("No se pudo confirmar el slot en LDSEUS para suusky: " + reservationId);
	        }
	    } catch (DataAccessException ex) {
	        throw new BookingSlotsDAOException("Error actualizando LDSEUS en booking: " + ex.getMessage(), ex);
	    }
	}

	@Override
	public TSBookResponseDTO getSlotBookInfo(final String _rdc, final String _orderNum, final Long _reserveId) 
	        throws BookingSlotsDAOException {
	    try {
	        final String rdcLimpio = (_rdc != null) ? _rdc.trim() : "";
	        final String orderNumLimpio = (_orderNum != null) ? _orderNum.trim() : "";

	        if (_reserveId == null) {
	            return null;
	        }
	        
	        List<TSBookResponseDTO> resultados = this.jdbcTemplate.query(SQL_SELECT_BOOK_SLOT, 
	            ps -> {
	                ps.setString(1, rdcLimpio);
	                ps.setString(2, orderNumLimpio);
	                ps.setLong(3, _reserveId);
	            }, 
	            (rs, rowNum) -> {
	                TSBookResponseDTO dto = new TSBookResponseDTO();
	                dto.setOrderNumber(orderNumLimpio);
	                
	                String fechaInicio = rs.getString("fecha_inicio");
	                dto.setRequestedDeliveryDate(fechaInicio != null ? fechaInicio.trim() : "");
	                
	                dto.setRequestedDeliveryTime(rs.getString("hora_inicio") != null ? rs.getString("hora_inicio").trim() : "");
	                dto.setRequestedDeliveryEndTime(rs.getString("hora_fin") != null ? rs.getString("hora_fin").trim() : "");
	                
	                String ref = rs.getString("reference");
	                dto.setReference(ref != null ? ref.trim() : "");
	                
	                dto.setReservationId(rs.getLong("reserva_id"));
	                return dto;
	            }
	        );

	        return resultados.isEmpty() ? null : resultados.get(0);
	        
	    } catch (DataAccessException ex) {
	        throw new BookingSlotsDAOException("Error en consulta TSBook: " + ex.getMessage(), ex);
	    }
	}

	/**
	 * Convierte "07:00:00.000Z" o "07:00" en "07:00" (5 caracteres para columnas CHAR(5) de AS400)
	 */
//	private String extraerHoraHHMM(String horaIso) {
//	    if (horaIso == null || horaIso.trim().isEmpty()) {
//	        return " ";
//	    }
//	    String limpia = horaIso.trim();
//	    return limpia.length() >= 5 ? limpia.substring(0, 5) : limpia;
//	}
	
	/**
	 * Combina uploadingDCT + hora formateada (ej: "RES_271124123" + "12:30:00.000Z" -> "RES_271124123 12.30h")
	 */
	private String formatearObservacionDescarga(String uploadingDCT, String uploadingTimeDCT) {
	    String codigo = (uploadingDCT != null) ? uploadingDCT.trim() : "";
	    String hora = "";
	    
	    if (uploadingTimeDCT != null && uploadingTimeDCT.trim().length() >= 5) {
	        // De "12:30:00.000Z" sacamos "12:30" y cambiamos ':' por '.' + 'h' -> "12.30h"
	        hora = uploadingTimeDCT.trim().substring(0, 5).replace(':', '.') + "h";
	    }
	    
	    return (codigo + " " + hora).trim();
	}
	
}
