@main def exec(cpgFile: String, sink: String, source: String) = {
  importCpg(cpgFile)
  val sinkArgs = cpg.call.name(sink).argument
  val flows =
    if (source.nonEmpty) sinkArgs.reachableByFlows(cpg.call.name(source)).l
    else sinkArgs.reachableByFlows(cpg.method.parameter).l
  println("YAGURA_FLOWS=" + flows.size)
  flows.take(50).zipWithIndex.foreach { case (flow, i) =>
    flow.elements.foreach { e =>
      val ln = e.lineNumber.map(_.toString).getOrElse("0")
      val code = e.code.replace("\n", " ").replace("\t", " ")
      println("YAGURA_STEP\t" + i + "\t" + e.location.filename + "\t" + ln + "\t" + code.take(160))
    }
  }
}
