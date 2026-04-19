// Simple wrapper component used to keep page panels visually consistent.
export default function Card({ title, children }) {
  return (
    <div className="card">
      {/* Only render the heading when a title was provided by the parent. */}
      {title ? <h2>{title}</h2> : null}
      {/* children represents whatever JSX is placed between <Card>...</Card>. */}
      {children}
    </div>
  )
}
