package com.bohoang.decision.engine;

import com.bohoang.decision.engine.model.PolicyParameters;
import com.bohoang.decision.engine.model.ProblemInstance;
import com.bohoang.decision.engine.model.SolveResult;

public interface AllocationSolver {

    SolveResult solve(ProblemInstance problem, PolicyParameters policy);
}
