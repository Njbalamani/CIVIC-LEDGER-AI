package gov.civicledger.repo;

import gov.civicledger.domain.Expenditure;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface ExpenditureRepository extends JpaRepository<Expenditure, Long> {

    List<Expenditure> findTop300ByOrderByExpenditureDateDesc();

    List<Expenditure> findByFiscalYearIdOrderByExpenditureDateDesc(Long fiscalYearId);

    List<Expenditure> findByDepartmentIdOrderByExpenditureDateDesc(Long departmentId);

    List<Expenditure> findByProjectIdOrderByExpenditureDateDesc(Long projectId);

    @Query("select coalesce(sum(e.amount), 0) from Expenditure e where e.fiscalYear.year = :year")
    BigDecimal sumForYear(@Param("year") Integer year);

    @Query("select coalesce(sum(e.amount), 0) from Expenditure e where e.fiscalYear.year = :year and e.department.id = :departmentId")
    BigDecimal sumForDepartmentYear(@Param("year") Integer year, @Param("departmentId") Long departmentId);

    @Query("select coalesce(sum(e.amount), 0) from Expenditure e where e.project.id = :projectId")
    BigDecimal sumForProject(@Param("projectId") Long projectId);

    @Query(value = "select d.id, d.name, coalesce(sum(e.amount),0) as total " +
            "from expenditure e join government_department d on d.id = e.department_id " +
            "join fiscal_year f on f.id = e.fiscal_year_id " +
            "where f.year = :year group by d.id, d.name order by total desc", nativeQuery = true)
    List<Object[]> sumByDepartment(@Param("year") Integer year);

    @Query(value = "select e.category, coalesce(sum(e.amount),0) as total " +
            "from expenditure e join fiscal_year f on f.id = e.fiscal_year_id " +
            "where f.year = :year group by e.category order by total desc", nativeQuery = true)
    List<Object[]> sumByCategory(@Param("year") Integer year);

    @Query(value = "select to_char(e.expenditure_date, 'YYYY-MM') as month, coalesce(sum(e.amount),0) as total " +
            "from expenditure e join fiscal_year f on f.id = e.fiscal_year_id " +
            "where f.year = :year group by 1 order by 1", nativeQuery = true)
    List<Object[]> sumByMonth(@Param("year") Integer year);

    @Query(value = "select e.category, count(*), coalesce(avg(e.amount),0), coalesce(stddev_pop(e.amount),0) " +
            "from expenditure e join fiscal_year f on f.id = e.fiscal_year_id " +
            "where f.year = :year group by e.category", nativeQuery = true)
    List<Object[]> categoryStatistics(@Param("year") Integer year);

    @Query(value = "select v.id, v.name, count(*), coalesce(sum(e.amount),0) " +
            "from expenditure e join vendor v on v.id = e.vendor_id " +
            "join fiscal_year f on f.id = e.fiscal_year_id " +
            "where f.year = :year group by v.id, v.name order by 4 desc", nativeQuery = true)
    List<Object[]> vendorSpending(@Param("year") Integer year);
}
