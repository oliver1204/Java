package com.ecosa.lab.report.web;

import com.ecosa.lab.common.exception.NotFoundException;
import com.ecosa.lab.outlet.domain.Outlet;
import com.ecosa.lab.outlet.service.OutletService;
import com.ecosa.lab.report.domain.DailyReport;
import com.ecosa.lab.report.service.DailyReportService;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

/**
 * @author Oliver
 */
@RestController
@RequestMapping("/api/outlets")
public class DailyReportController {
  private final DailyReportService dailyReportService;
  private final OutletService outletService;


  public DailyReportController(
    DailyReportService dailyReportService,
    OutletService outletService
  ) {
    this.outletService = outletService;
    this.dailyReportService = dailyReportService;
  }

  @GetMapping("/{outletId}/daily-report")
  public DailyReport getDailyReport(
    @PathVariable int outletId,
    @RequestParam(required = false) LocalDate date
  ) {
    Outlet outlet = outletService.findOutlet(outletId)
      .orElseThrow(() -> new NotFoundException("OUTLET_NOT_FOUND", "门店 " + outletId + " 不存在"));

    LocalDate searchDate = date != null ? date : LocalDate.now(outlet.zoneId());
    return dailyReportService.buildDailyReport(outletId, searchDate, outlet.zoneId());
  }
}
