@main def exec(cpgFile: String, symbol: String, limit: String) = {
  importCpg(cpgFile)
  val lim = try { limit.toInt } catch { case _: Exception => 50 }

  // entry_points heuristics (same as the entry_points query)
  val httpFile  = "(?i).*(view|controller|route|handler|endpoint|api|resource).*"
  val httpAnnot = "(?i).*(route|mapping|endpoint|get|post|put|delete|patch|request_method|api_view|path|operation|apicontroller|httpmethod).*"
  val reqParam  = "(?i)request|req|http_request|environ|httpcontext"
  val entries = cpg.method.internal.filter { m =>
    m.filename.matches(httpFile) ||
    m.annotation.name.exists(_.matches(httpAnnot)) ||
    m.parameter.name.exists(_.matches(reqParam))
  }.dedup.l

  // auth_checks heuristics (same as the auth_checks query)
  val authAnnot = "(?i).*(login_required|permission_required|requires_auth|authenticated|authorize|authorized|preauthorize|secured|roles_allowed|api_view|throttle_classes|permission_classes).*"
  val authCall  = "(?i)is_authenticated|isauthenticated|has_permission|check_permission|require_auth|authenticate|authorize|authorizeasync|isinrole|is_staff|is_superuser|has_role|check_auth|require_login|login_required"
  val authIds = cpg.method.internal.filter { m =>
    m.annotation.name.exists(_.matches(authAnnot)) ||
    m.call.name.exists(_.matches(authCall))
  }.dedup.l.map(_.id).toSet

  // sinks heuristics (same as the sinks query)
  val sqlP  = "execute|executemany|executescript|raw|runQuery|executeQuery|prepareStatement|createQuery|ExecuteReader|ExecuteNonQuery|ExecuteScalar|FromSqlRaw|ExecuteSqlRaw"
  val cmdP  = "system|popen|spawn|execve|check_output|Popen|ProcessBuilder|Runtime"
  val evalP = "eval|compile|exec|__import__"
  val deseP = "loads|load|unmarshal|deserialize|fromJson|readObject|parseXML"
  val fileP = "open|write|writelines|send_file|send_from_directory|FileOutputStream|FileWriter"
  val sinkPat = "(?i)" + sqlP + "|" + cmdP + "|" + evalP + "|" + deseP + "|" + fileP
  // Group each sink call by its enclosing method id. .start lifts the single
  // Call node into a traversal so .method is version-stable; a call has exactly
  // one enclosing method, hence headOption.
  val sinksByMethod = cpg.call.name(sinkPat).dedup.l
    .flatMap(c => c.start.method.headOption.map(m => (m.id, c)))
    .groupBy(_._1)
    .map { case (mid, pairs) => (mid, pairs.map(_._2)) }

  // BFS over the internal call graph from each unauthenticated entry point;
  // auth-check methods are never entered, so every surviving path is a
  // no-auth-on-path witness. BFS yields the shortest such path per sink.
  val maxDepth = 6
  val hardCap  = math.max(lim, 500)
  val lines    = scala.collection.mutable.ListBuffer.empty[String]
  val emitted  = scala.collection.mutable.Set.empty[(Long, Long)]
  for (entry <- entries if !authIds.contains(entry.id) && lines.size < hardCap) {
    var frontier = List(List(entry))
    val visited  = scala.collection.mutable.Set(entry.id)
    var depth = 0
    while (frontier.nonEmpty && depth <= maxDepth && lines.size < hardCap) {
      for (path <- frontier if lines.size < hardCap) {
        val cur = path.last
        for (snk <- sinksByMethod.getOrElse(cur.id, Nil) if lines.size < hardCap) {
          if (emitted.add((entry.id, snk.id))) {
            val hops = path.map(m => m.name + "(" + m.filename + ":" + m.lineNumber.getOrElse(0) + ")").mkString(" -> ")
            val sinkLoc = snk.location.filename + ":" + snk.lineNumber.getOrElse(0)
            val detail = (hops + " -> SINK " + snk.name + "(" + sinkLoc + ") :: " + snk.code.take(80))
              .replace("\n", " ").replace("\t", " ").take(400)
            lines += "YAGURA_NODE\t" + entry.filename + "\t" + entry.lineNumber.getOrElse(0) + "\t" + entry.name + "->" + snk.name + "\t" + detail
          }
        }
      }
      frontier = frontier.flatMap { path =>
        path.last.start.callee.internal.dedup.l
          .filterNot(m => authIds.contains(m.id) || visited.contains(m.id))
          .map { m => visited += m.id; path :+ m }
      }
      depth += 1
    }
  }
  println("YAGURA_COUNT=" + lines.size)
  lines.take(lim).foreach(println)
}