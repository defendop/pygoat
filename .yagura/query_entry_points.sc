@main def exec(cpgFile: String, symbol: String, limit: String) = {
  importCpg(cpgFile)
  val lim = try { limit.toInt } catch { case _: Exception => 50 }
  val httpFile  = "(?i).*(view|controller|route|handler|endpoint|api|resource).*"
  val httpAnnot = "(?i).*(route|mapping|endpoint|get|post|put|delete|patch|request_method|api_view|path|operation).*"
  val reqParam  = "(?i)request|req|http_request|environ"
  val results = cpg.method.internal.filter { m =>
    m.filename.matches(httpFile) ||
    m.annotation.name.exists(_.matches(httpAnnot)) ||
    m.parameter.name.exists(_.matches(reqParam))
  }.dedup.l
  println("YAGURA_COUNT=" + results.size)
  results.take(lim).foreach { m =>
    val detail = m.signature.take(120).replace("\n", " ").replace("\t", " ")
    println("YAGURA_NODE\t" + m.filename + "\t" + m.lineNumber.getOrElse(0) + "\t" + m.name + "\t" + detail)
  }
}