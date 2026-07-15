@main def exec(cpgFile: String, symbol: String, limit: String) = {
  importCpg(cpgFile)
  val lim = try { limit.toInt } catch { case _: Exception => 50 }
  val authAnnot = "(?i).*(login_required|permission_required|requires_auth|authenticated|authorized|preauthorize|secured|roles_allowed|api_view|throttle_classes|permission_classes).*"
  val authCall  = "(?i)is_authenticated|has_permission|check_permission|require_auth|authenticate|authorize|is_staff|is_superuser|has_role|check_auth|require_login|login_required"
  val results = cpg.method.internal.filter { m =>
    m.annotation.name.exists(_.matches(authAnnot)) ||
    m.call.name.exists(_.matches(authCall))
  }.dedup.l
  println("YAGURA_COUNT=" + results.size)
  results.take(lim).foreach { m =>
    val detail = m.signature.take(120).replace("\n", " ").replace("\t", " ")
    println("YAGURA_NODE\t" + m.filename + "\t" + m.lineNumber.getOrElse(0) + "\t" + m.name + "\t" + detail)
  }
}