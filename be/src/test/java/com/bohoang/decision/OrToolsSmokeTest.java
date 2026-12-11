package com.bohoang.decision;

import com.google.ortools.Loader;
import com.google.ortools.linearsolver.MPObjective;
import com.google.ortools.linearsolver.MPSolver;
import com.google.ortools.linearsolver.MPVariable;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class OrToolsSmokeTest {

    @Test
    void ortoolsLinearSolverWorksOnJava25() {
        Loader.loadNativeLibraries();

        MPSolver solver = MPSolver.createSolver("HIGHS");
        if (solver == null) {
            solver = MPSolver.createSolver("SCIP");
        }
        if (solver == null) {
            solver = MPSolver.createSolver("CBC");
        }
        assertNotNull(solver, "Expected HIGHS, SCIP, or CBC solver to be available");

        MPVariable x = solver.makeBoolVar("x");
        MPVariable y = solver.makeBoolVar("y");
        var c = solver.makeConstraint(0, 1, "limit");
        c.setCoefficient(x, 1);
        c.setCoefficient(y, 1);

        MPObjective obj = solver.objective();
        obj.setCoefficient(x, 10);
        obj.setCoefficient(y, 25);
        obj.setMaximization();

        MPSolver.ResultStatus status = solver.solve();
        assertEquals(MPSolver.ResultStatus.OPTIMAL, status);
        assertEquals(25.0, obj.value(), 1e-6);
        System.out.println("OR-Tools smoke test passed with solver: " + solver.solverVersion());
    }
}
