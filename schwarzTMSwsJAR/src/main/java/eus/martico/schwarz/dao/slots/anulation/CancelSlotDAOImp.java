package eus.martico.schwarz.dao.slots.anulation;

import java.util.List;

import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Repository;

import eus.martico.schwarz.dao.BaseGenDAO;
import eus.martico.schwarz.model.dto.SlotDTO;


/**
 * 
 * @author Martico S.L. :: ialfonso
 * @version 1.0
 * @see https://www.martico.es/
 *
 */
@Repository("cancelSlotsDAO")
public class CancelSlotDAOImp extends BaseGenDAO<SlotDTO> implements CancelSlotIDAO {

	//A. SELECT inicial: valida que la reserva existe y está activa ('15') para ese almacén y fecha
	private static final String SQL_SELECT_DELETE_INFO = 
	    "SELECT TRIM(d.dodest) || '-' || TRIM(CHAR(INT(s.sudoky))) AS reference " +
	    "FROM ldseus s, lddese d, ldalmx x " +
	    "WHERE TRIM(x.alxcmp4) = ? " +
	      "AND s.sualky = x.alxlky " +
	      "AND d.dodoky = s.sudoky " +
	      "AND s.sufech = ? " +
	      "AND s.suusky = ? " +
	      "AND s.suesta = '15' " +
	    "FETCH FIRST 1 ROW ONLY";

	//B.1. UPDATE (LDDESE): lee SUDOKY de LDSEUS antes de que se ponga a 0
	private static final String SQL_UPDATE_DELETE_LDDESE = 
	    "UPDATE LDDESE SET " +
	        "doesta = '00', " +
	        "doorky = 0, " +
	        "dofecg = '0001-01-01', " +
	        "dohocg = ' ', " +
	        "dodock = ' ', " +
	        "domatr = ' ', " +
	        "dotrky = 0, " +
	        "dotsky = 0, " +
	        "doremo = ' ', " +
	        "dofeen = '0001-01-01', " +
	        "doteen = ' ', " +
	        "dousca = 'TMS', " +
	        "dofeca = CURRENT_TIMESTAMP " +
	    "WHERE dodoky = (SELECT sudoky FROM ldseus WHERE suusky = ?)";

	//B.2. UPDATE (LDORCA): lee SUORKY de LDSEUS antes de que se ponga a 0
	private static final String SQL_UPDATE_DELETE_LDORCA = 
	    "UPDATE LDORCA SET " +
	        "octeen = ' ', " +
	        "ocfeen = '0001-01-01', " +
	        "ocesta = '00', " +
	        "ocmatr = ' ', " +
	        "ocremo = ' ', " +
	        "ocusca = 'TMS', " +
	        "ocfeca = CURRENT_TIMESTAMP " +
	    "WHERE ocorky = (SELECT suorky FROM ldseus WHERE suusky = ?)";

	//B.3. UPDATE (LDSEUS): libera el slot poniendo claves a 0
	private static final String SQL_UPDATE_DELETE_LDSEUS = 
	    "UPDATE LDSEUS SET " +
	        "suesta = '00', " +
	        "sudoky = 0, " +
	        "suorky = 0, " +
	        "suusca = 'TMS', " +
	        "sufeca = CURRENT_TIMESTAMP " +
	    "WHERE suusky = ?";
	
	
	@Override
	public String getReferenceToCancel(String _rdc, String _orderNo, String _deliveryDate, Long _reservationId) 
	        throws CancelSlotDAOException {
	    try {
	        List<String> refs = jdbcTemplate.query(SQL_SELECT_DELETE_INFO,
	            ps -> {
	                ps.setString(1, _rdc);
	                ps.setDate(2, java.sql.Date.valueOf(_deliveryDate));
	                ps.setLong(3, _reservationId);
	            },
	            (rs, rowNum) -> rs.getString("reference")
	        );
	        return refs.isEmpty() ? null : refs.get(0).trim();
	    } catch (DataAccessException e) {
	        throw new CancelSlotDAOException("Error al consultar la reserva para anular: " + e.getMessage());
	    }
	}
	
	
	@Override
	public void setCancelReservation(Long _reservationId) 
			throws CancelSlotDAOException {
	    try {
	        //IMPORTANTE: Mantener estrictamente este orden (1. LDDESE -> 2. LDORCA -> 3. LDSEUS)
	        jdbcTemplate.update(SQL_UPDATE_DELETE_LDDESE, _reservationId);
	        jdbcTemplate.update(SQL_UPDATE_DELETE_LDORCA, _reservationId);
	        jdbcTemplate.update(SQL_UPDATE_DELETE_LDSEUS, _reservationId);
	    } catch (DataAccessException e) {
	        throw new CancelSlotDAOException("Error ejecutando los UPDATE de anulación: " + e.getMessage());
	    }
	}
	
}
